package com.naotou.chat.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class ToolRegistry {

    private final Map<String, ChatTool> tools = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper();
    private static final Pattern TOOL_CALL_PATTERN = Pattern.compile("\\[TOOL:(\\w+)\\]\\s*(\\{[^}]*\\})?");

    public ToolRegistry(List<ChatTool> toolList) {
        toolList.forEach(tool -> tools.put(tool.getName(), tool));
    }

    public String getToolsPrompt() {
        if (tools.isEmpty()) return "";

        StringBuilder sb = new StringBuilder("\n\n## 可用工具\n你可以调用以下工具：\n\n");
        tools.values().forEach(tool -> {
            sb.append("- **").append(tool.getName()).append("**：")
              .append(tool.getDescription()).append("\n");
        });
        sb.append("\n调用方式：在回复中使用 [TOOL:工具名] {\"参数\":\"值\"} 格式\n");
        return sb.toString();
    }

    public String processToolCalls(String content) {
        Matcher matcher = TOOL_CALL_PATTERN.matcher(content);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String toolName = matcher.group(1);
            String argsStr = matcher.group(2);

            ChatTool tool = tools.get(toolName);
            if (tool != null) {
                try {
                    JsonNode args = argsStr != null ? mapper.readTree(argsStr) : mapper.createObjectNode();
                    String toolResult = tool.execute(args);
                    matcher.appendReplacement(result, Matcher.quoteReplacement(toolResult));
                } catch (Exception e) {
                    log.error("工具调用失败: " + toolName, e);
                    matcher.appendReplacement(result, "[工具调用失败]");
                }
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
