/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.nageoffer.ai.ragent.mcp.executor;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.JsonSchema;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class EmployeeProfileMcpExecutor {

    private static final String TOOL_ID = "employee_profile_query";

    private static final Map<String, EmployeeProfile> EMPLOYEES = Map.of(
            "u_10086", new EmployeeProfile(
                    "u_10086", "陈多", "研发部", "后端工程师", "P5", "张经理",
                    "full_time", "上海", "2023-07-10", List.of("employee"), "研发成本中心"
            ),
            "u_10087", new EmployeeProfile(
                    "u_10087", "李敏", "人力资源部", "HRBP", "P6", "周总",
                    "full_time", "杭州", "2021-03-18", List.of("employee", "hrbp"), "人力成本中心"
            ),
            "u_10088", new EmployeeProfile(
                    "u_10088", "王强", "财务部", "财务专员", "P4", "钱经理",
                    "full_time", "北京", "2022-11-01", List.of("employee", "finance"), "财务成本中心"
            ),
            "admin", new EmployeeProfile(
                    "admin", "管理员", "信息中心", "系统管理员", "M2", "CEO",
                    "full_time", "上海", "2020-01-01", List.of("admin"), "信息中心"
            )
    );

    @Bean
    public McpServerFeatures.SyncToolSpecification employeeProfileToolSpecification() {
        return new McpServerFeatures.SyncToolSpecification(buildTool(),
                (exchange, request) -> handleCall(request));
    }

    private Tool buildTool() {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("userId", Map.of(
                "type", "string",
                "description", "用户ID，例如 u_10086、u_10087、u_10088、admin"
        ));
        properties.put("includeSensitive", Map.of(
                "type", "boolean",
                "description", "是否返回敏感字段，默认 false；模拟工具中仅 admin 会返回敏感字段",
                "default", false
        ));
        properties.put("purpose", Map.of(
                "type", "string",
                "description", "查询用途，例如 travel_policy、approval_routing、permission_context、general",
                "enum", List.of("travel_policy", "approval_routing", "permission_context", "general"),
                "default", "general"
        ));

        JsonSchema inputSchema = new JsonSchema(
                "object", properties, List.of("userId"), null, null, null);

        return Tool.builder()
                .name(TOOL_ID)
                .description("查询员工组织画像，包括部门、岗位、职级、直属领导、办公城市、用工类型、角色等，用于结合制度文档做个性化判断")
                .inputSchema(inputSchema)
                .build();
    }

    private CallToolResult handleCall(CallToolRequest request) {
        long startMs = System.currentTimeMillis();
        try {
            Map<String, Object> args = request.arguments() != null ? request.arguments() : Map.of();
            String userId = stringArg(args, "userId");
            String purpose = stringArg(args, "purpose");
            boolean includeSensitive = booleanArg(args, "includeSensitive");
            if (purpose == null || purpose.isBlank()) {
                purpose = "general";
            }

            EmployeeProfile profile = EMPLOYEES.get(userId);
            if (profile == null) {
                return successResult("""
                        {
                          "found": false,
                          "reason": "未找到员工档案",
                          "userId": "%s"
                        }
                        """.formatted(userId).trim());
            }

            boolean canSeeSensitive = includeSensitive && profile.roles().contains("admin");
            String result = """
                    {
                      "found": true,
                      "purpose": "%s",
                      "employee": {
                        "userId": "%s",
                        "name": "%s",
                        "department": "%s",
                        "position": "%s",
                        "jobLevel": "%s",
                        "manager": "%s",
                        "employmentType": "%s",
                        "location": "%s",
                        "roles": %s,
                        "costCenter": "%s"%s
                      },
                      "hints": %s
                    }
                    """.formatted(
                    purpose,
                    profile.userId(),
                    profile.name(),
                    profile.department(),
                    profile.position(),
                    profile.jobLevel(),
                    profile.manager(),
                    profile.employmentType(),
                    profile.location(),
                    quoteList(profile.roles()),
                    profile.costCenter(),
                    canSeeSensitive ? ",\n        \"hireDate\": \"" + profile.hireDate() + "\"" : "",
                    quoteList(resolveHints(profile, purpose))
            ).trim();

            log.info("MCP 员工档案查询完成, toolId={}, userId={}, purpose={}, elapsed={}ms",
                    TOOL_ID, userId, purpose, System.currentTimeMillis() - startMs);
            return successResult(result);
        } catch (Exception e) {
            log.error("MCP 员工档案查询失败, toolId={}, elapsed={}ms", TOOL_ID, System.currentTimeMillis() - startMs, e);
            return errorResult("员工档案查询失败: " + e.getMessage());
        }
    }

    private static List<String> resolveHints(EmployeeProfile profile, String purpose) {
        return switch (purpose) {
            case "travel_policy" -> List.of(
                    "可结合 jobLevel 判断差旅住宿标准",
                    "可结合 location 判断是否为本地或异地出差",
                    "可结合 department 判断成本中心"
            );
            case "approval_routing" -> List.of(
                    "直属领导为 " + profile.manager(),
                    "可将 manager 作为下一审批人",
                    "可结合 costCenter 判断预算归属"
            );
            case "permission_context" -> List.of(
                    "可结合 roles 和 department 做知识库权限判断",
                    "HR/财务类制度建议继续调用 permission_check"
            );
            default -> List.of("员工基础画像可用于制度问答的个性化补充");
        };
    }

    private static String stringArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        return val != null ? val.toString() : null;
    }

    private static boolean booleanArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val instanceof Boolean bool) {
            return bool;
        }
        return val != null && Boolean.parseBoolean(val.toString());
    }

    private static String quoteList(List<String> values) {
        return values.stream()
                .map(value -> "\"" + value + "\"")
                .toList()
                .toString();
    }

    private static CallToolResult successResult(String text) {
        return CallToolResult.builder()
                .content(List.of(new TextContent(text)))
                .isError(false)
                .build();
    }

    private static CallToolResult errorResult(String message) {
        return CallToolResult.builder()
                .content(List.of(new TextContent(message)))
                .isError(true)
                .build();
    }

    private record EmployeeProfile(
            String userId,
            String name,
            String department,
            String position,
            String jobLevel,
            String manager,
            String employmentType,
            String location,
            String hireDate,
            List<String> roles,
            String costCenter
    ) {
    }
}
