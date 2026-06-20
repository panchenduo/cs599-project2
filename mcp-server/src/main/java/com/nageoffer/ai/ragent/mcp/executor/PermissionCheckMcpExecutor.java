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
public class PermissionCheckMcpExecutor {

    private static final String TOOL_ID = "permission_check";

    private static final Map<String, UserPermissionProfile> USER_PROFILES = Map.of(
            "u_10086", new UserPermissionProfile("u_10086", "陈多", "研发部", List.of("employee"), List.of("public", "internal", "tech")),
            "u_10087", new UserPermissionProfile("u_10087", "李敏", "人力资源部", List.of("employee", "hrbp"), List.of("public", "internal", "hr")),
            "u_10088", new UserPermissionProfile("u_10088", "王强", "财务部", List.of("employee", "finance"), List.of("public", "internal", "finance")),
            "admin", new UserPermissionProfile("admin", "管理员", "信息中心", List.of("admin"), List.of("public", "internal", "tech", "hr", "finance", "confidential"))
    );

    private static final Map<String, ResourcePolicy> RESOURCE_POLICIES = Map.of(
            "kb_hr_policy", new ResourcePolicy("人事制度知识库", List.of("hr", "internal"), List.of("hrbp", "admin")),
            "kb_finance_policy", new ResourcePolicy("财务制度知识库", List.of("finance", "internal"), List.of("finance", "admin")),
            "kb_it_support", new ResourcePolicy("IT支持知识库", List.of("tech", "internal"), List.of("employee", "admin")),
            "doc_salary_policy_2026", new ResourcePolicy("薪酬绩效制度", List.of("hr", "confidential"), List.of("hrbp", "admin")),
            "doc_travel_policy", new ResourcePolicy("差旅报销制度", List.of("finance", "internal"), List.of("employee", "finance", "admin"))
    );

    @Bean
    public McpServerFeatures.SyncToolSpecification permissionCheckToolSpecification() {
        return new McpServerFeatures.SyncToolSpecification(buildTool(),
                (exchange, request) -> handleCall(request));
    }

    private Tool buildTool() {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("userId", Map.of(
                "type", "string",
                "description", "用户ID，例如 u_10086、u_10087、u_10088、admin"
        ));
        properties.put("resourceType", Map.of(
                "type", "string",
                "description", "资源类型：knowledge_base、document、chunk、admin_page",
                "enum", List.of("knowledge_base", "document", "chunk", "admin_page")
        ));
        properties.put("resourceId", Map.of(
                "type", "string",
                "description", "资源ID，例如 kb_hr_policy、kb_finance_policy、kb_it_support、doc_salary_policy_2026、doc_travel_policy"
        ));
        properties.put("action", Map.of(
                "type", "string",
                "description", "操作类型：read、write、manage，默认 read",
                "enum", List.of("read", "write", "manage"),
                "default", "read"
        ));

        JsonSchema inputSchema = new JsonSchema(
                "object", properties, List.of("userId", "resourceType", "resourceId"), null, null, null);

        return Tool.builder()
                .name(TOOL_ID)
                .description("校验用户是否有权限访问指定知识库、文档或管理资源，返回允许/拒绝、原因、用户角色与资源策略")
                .inputSchema(inputSchema)
                .build();
    }

    private CallToolResult handleCall(CallToolRequest request) {
        long startMs = System.currentTimeMillis();
        try {
            Map<String, Object> args = request.arguments() != null ? request.arguments() : Map.of();
            String userId = stringArg(args, "userId");
            String resourceType = stringArg(args, "resourceType");
            String resourceId = stringArg(args, "resourceId");
            String action = stringArg(args, "action");
            if (action == null || action.isBlank()) {
                action = "read";
            }

            UserPermissionProfile user = USER_PROFILES.get(userId);
            if (user == null) {
                return successResult("""
                        {
                          "allowed": false,
                          "reason": "未找到用户或用户未登录",
                          "userId": "%s",
                          "resourceType": "%s",
                          "resourceId": "%s",
                          "action": "%s"
                        }
                        """.formatted(userId, resourceType, resourceId, action).trim());
            }

            if ("admin_page".equals(resourceType)) {
                boolean allowed = user.roles().contains("admin");
                return successResult(buildResult(user, null, allowed,
                        allowed ? "管理员允许访问后台资源" : "仅管理员可访问后台资源",
                        resourceType, resourceId, action));
            }

            ResourcePolicy policy = RESOURCE_POLICIES.get(resourceId);
            if (policy == null) {
                return successResult(buildResult(user, null, false,
                        "资源未配置权限策略，默认拒绝访问",
                        resourceType, resourceId, action));
            }

            boolean hasRole = policy.allowedRoles().stream().anyMatch(user.roles()::contains);
            boolean hasScope = policy.requiredScopes().stream().anyMatch(user.scopes()::contains);
            boolean writeAction = "write".equals(action) || "manage".equals(action);
            boolean allowed = user.roles().contains("admin") || (hasRole && hasScope && !writeAction);
            String reason;
            if (allowed) {
                reason = "用户角色与资源访问范围匹配";
            } else if (writeAction) {
                reason = "模拟权限策略仅允许只读访问，写操作需要管理员";
            } else {
                reason = "用户角色或访问范围不满足资源策略";
            }

            log.info("MCP 权限校验完成, toolId={}, userId={}, resourceId={}, allowed={}, elapsed={}ms",
                    TOOL_ID, userId, resourceId, allowed, System.currentTimeMillis() - startMs);
            return successResult(buildResult(user, policy, allowed, reason, resourceType, resourceId, action));
        } catch (Exception e) {
            log.error("MCP 权限校验失败, toolId={}, elapsed={}ms", TOOL_ID, System.currentTimeMillis() - startMs, e);
            return errorResult("权限校验失败: " + e.getMessage());
        }
    }

    private static String buildResult(UserPermissionProfile user,
                                      ResourcePolicy policy,
                                      boolean allowed,
                                      String reason,
                                      String resourceType,
                                      String resourceId,
                                      String action) {
        String policyBlock = policy == null
                ? "null"
                : """
                  {
                    "name": "%s",
                    "requiredScopes": %s,
                    "allowedRoles": %s
                  }
                  """.formatted(policy.name(), quoteList(policy.requiredScopes()), quoteList(policy.allowedRoles())).trim();
        return """
                {
                  "allowed": %s,
                  "reason": "%s",
                  "user": {
                    "userId": "%s",
                    "name": "%s",
                    "department": "%s",
                    "roles": %s,
                    "scopes": %s
                  },
                  "resource": {
                    "resourceType": "%s",
                    "resourceId": "%s",
                    "action": "%s",
                    "policy": %s
                  }
                }
                """.formatted(
                allowed,
                reason,
                user.userId(),
                user.name(),
                user.department(),
                quoteList(user.roles()),
                quoteList(user.scopes()),
                resourceType,
                resourceId,
                action,
                policyBlock
        ).trim();
    }

    private static String quoteList(List<String> values) {
        return values.stream()
                .map(value -> "\"" + value + "\"")
                .toList()
                .toString();
    }

    private static String stringArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        return val != null ? val.toString() : null;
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

    private record UserPermissionProfile(
            String userId,
            String name,
            String department,
            List<String> roles,
            List<String> scopes
    ) {
    }

    private record ResourcePolicy(
            String name,
            List<String> requiredScopes,
            List<String> allowedRoles
    ) {
    }
}
