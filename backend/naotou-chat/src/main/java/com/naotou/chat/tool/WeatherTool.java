package com.naotou.chat.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class WeatherTool implements ChatTool {

    private static final ObjectMapper mapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getName() {
        return "get_weather";
    }

    @Override
    public String getDescription() {
        return "查询指定城市的天气情况";
    }

    @Override
    public JsonNode getParametersSchema() {
        ObjectNode schema = mapper.createObjectNode();
        schema.put("type", "object");

        ObjectNode properties = mapper.createObjectNode();
        ObjectNode cityProp = mapper.createObjectNode();
        cityProp.put("type", "string");
        cityProp.put("description", "城市名称，如：北京、上海");
        properties.set("city", cityProp);

        schema.set("properties", properties);

        ArrayNode required = mapper.createArrayNode();
        required.add("city");
        schema.set("required", required);

        return schema;
    }

    @Override
    public String execute(JsonNode arguments) {
        try {
            String city = arguments.get("city").asText();
            // 使用高德天气API（免费）
            String url = "https://restapi.amap.com/v3/weather/weatherInfo?city=" + city + "&key=YOUR_API_KEY";

            // 简化实现：返回模拟数据
            return String.format("%s今天天气晴朗，气温15-25℃，适宜出行。", city);

            // 实际使用时取消注释：
            // String response = restTemplate.getForObject(url, String.class);
            // JsonNode result = mapper.readTree(response);
            // return parseWeatherData(result);

        } catch (Exception e) {
            log.error("查询天气失败", e);
            return "抱歉，暂时无法查询天气信息";
        }
    }
}
