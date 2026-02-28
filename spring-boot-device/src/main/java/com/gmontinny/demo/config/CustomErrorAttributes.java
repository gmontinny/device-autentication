package com.gmontinny.demo.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Slf4j
@Component
public class CustomErrorAttributes extends DefaultErrorAttributes {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> errorAttributes = super.getErrorAttributes(request, options);
        Throwable error = getError(request);

        if (error instanceof ResponseStatusException rse) {
            String reason = rse.getReason();
            if (reason != null && reason.startsWith("{")) {
                try {
                    Map<String, Object> keycloakError = objectMapper.readValue(reason, Map.class);
                    errorAttributes.put("error", keycloakError.get("error"));
                    errorAttributes.put("error_description", keycloakError.get("error_description"));
                } catch (JsonProcessingException e) {
                    errorAttributes.put("message", reason);
                }
            } else if (reason != null) {
                errorAttributes.put("message", reason);
            }
        }

        return errorAttributes;
    }
}
