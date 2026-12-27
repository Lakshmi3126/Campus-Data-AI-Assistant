
package com.campusassistant.service;

import com.campusassistant.config.OpenAIConfig;
import com.campusassistant.dto.OpenAIStructuredResponse;
import com.campusassistant.exception.OpenAIException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class OpenAIService {

    private static final Logger logger =
            LoggerFactory.getLogger(OpenAIService.class);

    private final RestClient openAiRestClient;
    private final OpenAIConfig openAIConfig;
    private final ObjectMapper objectMapper;

    public OpenAIService(
            RestClient openAiRestClient,
            OpenAIConfig openAIConfig,
            ObjectMapper objectMapper) {

        this.openAiRestClient = openAiRestClient;
        this.openAIConfig = openAIConfig;
        this.objectMapper = objectMapper;
    }

    /**
     * Generates SQL using Nemotron through OpenRouter.
     */
    public OpenAIStructuredResponse generateSql(
            String schemaDescription,
            String userQuestion,
            String previousQuestion,
            String previousSql) {

        if (openAIConfig.getApiKey() == null
                || openAIConfig.getApiKey().isBlank()) {

            throw new OpenAIException(
                    "OpenRouter API key is missing. "
                    + "Please configure OPENROUTER_API_KEY."
            );
        }

        String systemPrompt = buildSystemPrompt(schemaDescription);

        List<Map<String, String>> messages = new ArrayList<>();

        messages.add(Map.of(
                "role", "system",
                "content", systemPrompt
        ));

        // Include previous conversation for follow-up questions.
        if (previousQuestion != null
                && !previousQuestion.isBlank()
                && previousSql != null
                && !previousSql.isBlank()) {

            messages.add(Map.of(
                    "role", "user",
                    "content", previousQuestion
            ));

            messages.add(Map.of(
                    "role", "assistant",
                    "content", previousSql
            ));
        }

        messages.add(Map.of(
                "role", "user",
                "content", userQuestion
        ));

        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("model", openAIConfig.getModel());
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0);
        requestBody.put("max_tokens", 3000);

        try {
            logger.info(
                    "Calling AI model '{}' through OpenRouter for question: {}",
                    openAIConfig.getModel(),
                    userQuestion
            );

            String responseBody = openAiRestClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::isError,
                            (request, response) -> {

                                String errorText;

                                try {
                                    errorText = new String(
                                            response.getBody().readAllBytes(),
                                            java.nio.charset.StandardCharsets.UTF_8
                                    );
                                } catch (Exception ex) {
                                    errorText =
                                            "Could not read error response: "
                                            + ex.getMessage();
                                }

                                logger.error(
                                        "OpenRouter API error ({}): {}",
                                        response.getStatusCode(),
                                        errorText
                                );

                                throw new OpenAIException(
                                        "OpenRouter API returned error ("
                                        + response.getStatusCode()
                                        + "): "
                                        + errorText
                                );
                            }
                    )
                    .body(String.class);

            return parseStructuredResponse(responseBody);

        } catch (OpenAIException e) {
            throw e;

        } catch (Exception e) {
            logger.error(
                    "Failed to communicate with OpenRouter: {}",
                    e.getMessage(),
                    e
            );

            throw new OpenAIException(
                    "Failed to call OpenRouter API: " + e.getMessage(),
                    e
            );
        }
    }

    /**
     * Generates a concise summary based on executed SQL and database results.
     */
    public String generateSummary(
            String question,
            String sql,
            List<Map<String, Object>> rows) {

        if (rows == null || rows.isEmpty()) {
            return "No matching records were found in the database "
                    + "for the given criteria.";
        }

        if (openAIConfig.getApiKey() == null
                || openAIConfig.getApiKey().isBlank()) {

            return "Retrieved "
                    + rows.size()
                    + " matching records from the database.";
        }

        try {
            // Include all rows when there are 20 or fewer.
            // For larger results, send a sample and disclose that it is partial.
            boolean allRowsIncluded = rows.size() <= 20;

            List<Map<String, Object>> data = allRowsIncluded
                    ? rows
                    : rows.subList(0, 10);

            String dataJson = objectMapper.writeValueAsString(data);

            String prompt = """
                    You are a precise campus database analyst.

                    Summarize the executed SQL query results accurately
                    in 2-3 concise sentences.

                    STRICT RULES:
                    1. Use ONLY the supplied SQL, question and database results.
                    2. Never invent student names, department names,
                       numbers or statistics.
                    3. Account for every returned record when all records
                       are supplied.
                    4. Never omit a returned department or record when
                       asked to identify all qualifying results.
                    5. Respect all conditions already enforced by the SQL query.
                    6. If the SQL contains a HAVING condition, acknowledge
                       that the returned groups have already passed that condition.
                    7. Never claim that additional data is needed to verify
                       a condition that the executed SQL has already enforced.
                    8. Distinguish between the total number of returned
                       records and the number of records included in the supplied data.
                    9. If only a sample is supplied, do not claim that
                       the sample contains every matching record.
                    10. If no records are returned, state that no matching
                        records were found.

                    Original user question:
                    """ + question + """

                    Executed SQL:
                    """ + sql + """

                    Total rows returned by database: """ + rows.size() + """

                    All rows included: """ + allRowsIncluded + """

                    Database results:
                    """ + dataJson + """

                    Write a factual summary that directly answers
                    the user's question.
                    """;

            Map<String, Object> requestBody = Map.of(
                    "model", openAIConfig.getModel(),
                    "messages", List.of(
                            Map.of(
                                    "role",
                                    "system",
                                    "content",
                                    "You are a precise analytical assistant. "
                                    + "Never contradict the supplied database results."
                            ),
                            Map.of(
                                    "role",
                                    "user",
                                    "content",
                                    prompt
                            )
                    ),
                    "temperature", 0,
                    "max_tokens", 500
            );

            String responseBody = openAiRestClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode choices = root.path("choices");

            if (!choices.isArray() || choices.isEmpty()) {
                throw new OpenAIException(
                        "OpenRouter returned no summary choices."
                );
            }

            JsonNode choice = choices.get(0);

            if ("length".equalsIgnoreCase(
                    choice.path("finish_reason").asText())) {

                throw new OpenAIException(
                        "AI summary was incomplete because the token limit "
                        + "was reached."
                );
            }

            String summary = choice.path("message")
                    .path("content")
                    .asText("")
                    .trim();

            if (summary.isBlank()) {
                throw new OpenAIException(
                        "Nemotron returned an empty summary."
                );
            }

            return summary;

        } catch (Exception e) {
            logger.warn(
                    "Could not generate AI summary (fallback used): {}",
                    e.getMessage()
            );

            return "Successfully retrieved "
                    + rows.size()
                    + " records from the database matching your criteria.";
        }
    }

    /**
     * Extracts complete SQL from the OpenRouter chat completion response.
     */
    private OpenAIStructuredResponse parseStructuredResponse(
            String responseBody) {

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode choices = root.path("choices");

            if (!choices.isArray() || choices.isEmpty()) {
                throw new OpenAIException(
                        "Nemotron returned no completion choices."
                );
            }

            JsonNode choice = choices.get(0);

            String finishReason = choice.path("finish_reason")
                    .asText("");

            // Never use an incomplete response.
            if ("length".equalsIgnoreCase(finishReason)) {
                throw new OpenAIException(
                        "Nemotron response was incomplete because "
                        + "the token limit was reached."
                );
            }

            if (!"stop".equalsIgnoreCase(finishReason)) {
                throw new OpenAIException(
                        "Nemotron did not complete its response. "
                        + "Finish reason: " + finishReason
                );
            }

            String content = choice.path("message")
                    .path("content")
                    .asText("")
                    .trim();

            if (content.isBlank()) {
                throw new OpenAIException(
                        "Nemotron returned empty SQL content. "
                        + "Reasoning text will not be executed."
                );
            }

            logger.debug(
                    "Received completed response from Nemotron."
            );

            // Remove Markdown SQL code fences, if present.
            content = content.replaceAll(
                    "(?is)^\\s*```(?:sql)?\\s*",
                    ""
            );

            content = content.replaceAll(
                    "(?is)\\s*```\\s*$",
                    ""
            ).trim();

            String sql = content;

            String explanation =
                    "SQL generated using Nemotron through OpenRouter.";

            String queryType = "SELECT";

            // Backward compatibility with structured JSON responses.
            if (content.startsWith("{")) {

                JsonNode contentNode = objectMapper.readTree(content);

                sql = contentNode.path("generatedSql")
                        .asText("");

                if (sql.isBlank()) {
                    sql = contentNode.path("sql")
                            .asText("");
                }

                if (sql.isBlank()) {
                    sql = contentNode.path("query")
                            .asText("");
                }

                explanation = contentNode.path("explanation")
                        .asText(explanation);

                queryType = contentNode.path("queryType")
                        .asText("SELECT");
            }

            sql = sql.trim();

            if (sql.isBlank()) {
                throw new OpenAIException(
                        "Nemotron response did not contain a SQL query."
                );
            }

            // Only SELECT or WITH queries are accepted here.
            // SQLValidationService performs the actual safety validation.
            if (!sql.matches("(?is)^(SELECT|WITH)\\b.*")) {
                throw new OpenAIException(
                        "Nemotron response does not begin with "
                        + "a supported read-only SQL query."
                );
            }

            logger.info(
                    "Successfully extracted SQL from Nemotron response."
            );

            return new OpenAIStructuredResponse(
                    sql,
                    explanation,
                    queryType
            );

        } catch (OpenAIException e) {
            throw e;

        } catch (Exception e) {
            logger.error(
                    "Failed to parse Nemotron response: {}",
                    e.getMessage(),
                    e
            );

            throw new OpenAIException(
                    "Failed to parse SQL response from Nemotron: "
                    + e.getMessage(),
                    e
            );
        }
    }

    /**
     * Builds the system prompt containing the database schema
     * and SQL generation rules.
     */
    private String buildSystemPrompt(String schemaDescription) {

        return """
                You are an expert AI Database Architect and SQL Generator
                for a university campus management system.

                Your role is to convert natural language queries into
                safe, standard MySQL SELECT queries.

                DATABASE SCHEMA:
                """ + schemaDescription + """

                STRICT GENERATION RULES:

                1. ONLY generate SELECT queries. Never generate INSERT,
                   UPDATE, DELETE, DROP, ALTER, TRUNCATE, or schema modifications.

                2. Never generate multiple SQL statements or
                   semicolon-separated stacks.

                3. Only use the allowed tables:
                   students, departments, attendance, marks, placements.

                4. Join tables correctly using proper foreign keys:
                   - students.department_id = departments.department_id
                   - attendance.student_id = students.student_id
                   - marks.student_id = students.student_id
                   - placements.student_id = students.student_id

                5. Use meaningful column aliases
                   (e.g. AVG(s.cgpa) AS average_cgpa).

                6. For department filtering, use the actual department names
                   and department codes provided in the live schema.
                   Compare case-insensitively when appropriate.
                   Never assume a department abbreviation or code
                   that is not present in the schema.

                7. For attendance below 75%, filter using:
                   WHERE a.attendance_percentage < 75.00.

                8. Return ONLY one complete, executable MySQL SELECT query.
                   Do not return JSON, reasoning, explanations,
                   conversational preamble, or Markdown code fences.

                9. Never return incomplete SQL.

                10. CONVERSATIONAL FOLLOW-UP RULES:
                    - When a user asks a follow-up question, treat the
                      previous SQL query as the starting point.
                    - Preserve ALL existing WHERE conditions and filters
                      unless the user explicitly asks to remove or change them.
                    - Preserve the previous ORDER BY clause unless the user
                      asks for a different sorting order.
                    - Preserve the previous LIMIT value unless the user
                      explicitly asks for a different number of results.
                    - Preserve existing JOINs, GROUP BY and HAVING clauses
                      unless the follow-up requires a change.
                    - When the user asks to add a column, add the required
                      column and JOIN without unnecessarily changing
                      existing query conditions.
                    - When adding a new filter, combine it with existing
                      filters using AND and use parentheses when mixing
                      AND and OR.
                    - Never replace an existing LIMIT with 100 or another
                      default value when a previous LIMIT already exists.
                    - Modify only the parts of the previous query that
                      the user's follow-up request requires.

                11. AGGREGATION AND JOIN RULES:
                    - When the user asks for results for EACH or EVERY
                      department, return all departments unless a filter
                      is explicitly requested.
                    - When the user asks to INCLUDE departments even if
                      they have no matching records, use LEFT JOIN.
                    - Start the query from the table whose records must
                      all be preserved.
                    - Do not use INNER JOIN if it would exclude records
                      the user explicitly wants included.
                    - Do not add LIMIT 1 when the user asks for results
                      for each department.
                    - Use GROUP BY for department-level aggregate results.
                    - For departments with no attendance records, preserve
                      the department and allow AVG(a.attendance_percentage)
                      to return NULL.
                    - Do not silently exclude departments with no matching
                      students or attendance records.
                    - When joining multiple one-to-many tables, avoid
                      multiplying records and inflating aggregate values.
                    - Use COUNT(DISTINCT student_id) when counting unique
                      students across multiple records.
                    - Consider pre-aggregating one-to-many tables in
                      subqueries before joining them.

                12. Avoid using SQL reserved keywords as column aliases.

                13. Use descriptive aliases such as student_rank
                    instead of rank.

                14. When using window functions, ensure the SQL syntax
                    is compatible with MySQL 8.0+.

                15. For ranking queries, use RANK() OVER
                    (PARTITION BY ... ORDER BY ...) when ranking within groups.

                16. MYSQL WINDOW FUNCTION RESTRICTIONS:
                    - Never use a window function directly in WHERE,
                      GROUP BY, or HAVING clauses.
                    - Window functions may be used in SELECT and ORDER BY.
                    - If filtering based on a window function result,
                      use a CTE or derived table and filter in the outer SELECT.
                    - Never compare a column directly with a window function
                      inside WHERE.

                17. DEPARTMENT AVERAGE COMPARISONS:
                    - When asked to find students whose CGPA is above
                      their department's average, use a correlated subquery:

                      WHERE s.cgpa > (
                          SELECT AVG(s2.cgpa)
                          FROM students s2
                          WHERE s2.department_id = s.department_id
                      )

                    - Do not use AVG() OVER (PARTITION BY ...)
                      directly in the WHERE clause for this comparison.

                18. Always generate executable MySQL 8.0+ SQL.

                FINAL OUTPUT REQUIREMENT:
                Return only the complete SQL query.
                """;
    }
}
