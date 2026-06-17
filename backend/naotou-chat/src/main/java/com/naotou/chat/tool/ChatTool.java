package com.naotou.chat.tool;

import com.fasterxml.jackson.databind.JsonNode;

public interface ChatTool {
    String getName();
    String getDescription();
    JsonNode getParametersSchema();
    String execute(JsonNode arguments);
}
