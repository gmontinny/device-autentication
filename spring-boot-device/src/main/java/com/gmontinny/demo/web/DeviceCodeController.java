package com.gmontinny.demo.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/device")
public class DeviceCodeController {

    private final WebClient webClient;
    private final ReactiveClientRegistrationRepository clientRegistrationRepository;
    private final String deviceOAuthEndpoint;
    private final String keycloakPublicUrl;
    private final String realm;

    public DeviceCodeController(
            WebClient webClient,
            ReactiveClientRegistrationRepository clientRegistrationRepository,
            @Value("${keycloak-client.device-oauth-endpoint}") String deviceOAuthEndpoint,
            @Value("${keycloak-client.public-url}") String keycloakPublicUrl,
            @Value("${keycloak-client.realm}") String realm) {
        this.webClient = webClient;
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.deviceOAuthEndpoint = deviceOAuthEndpoint;
        this.keycloakPublicUrl = keycloakPublicUrl;
        this.realm = realm;
    }

    @GetMapping("/code")
    public Mono<DeviceCodeResponse> getDeviceCode() {
        return clientRegistrationRepository.findByRegistrationId("keycloak")
                .flatMap(registration -> {
                    MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
                    params.add("client_id", registration.getClientId());
                    params.add("scope", String.join(" ", registration.getScopes()));

                    return webClient.post()
                            .uri(deviceOAuthEndpoint)
                            .headers(headers -> headers.setBasicAuth(registration.getClientId(),
                                    registration.getClientSecret()))
                            .body(BodyInserters.fromFormData(params))
                            .retrieve()
                            .bodyToMono(DeviceCodeResponse.class)
                            .doOnNext(response -> {
                                String publicVerificationUri = keycloakPublicUrl + "/realms/" + realm + "/device";
                                response.setVerificationUri(publicVerificationUri);
                                response.setVerificationUriComplete(publicVerificationUri + "?user_code=" + response.getUserCode());
                                log.info("Device code requested for client: {}, user code: {}",
                                        registration.getClientId(), response.getUserCode());
                            });
                });
    }


    @GetMapping("/token")
    public Mono<TokenResponse> getToken(@RequestParam String deviceCode) {
        return clientRegistrationRepository.findByRegistrationId("keycloak")
                .flatMap(registration -> {
                    MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
                    params.add("grant_type", AuthorizationGrantType.DEVICE_CODE.getValue());
                    params.add("device_code", deviceCode);
                    params.add("client_id", registration.getClientId());

                    return webClient.post()
                            .uri(registration.getProviderDetails().getTokenUri())
                            .headers(headers -> headers.setBasicAuth(registration.getClientId(),
                                    registration.getClientSecret()))
                            .body(BodyInserters.fromFormData(params))
                            .retrieve()
                            .onStatus(HttpStatusCode::is4xxClientError, response ->
                                response.bodyToMono(String.class)
                                    .flatMap(body -> {
                                        log.debug("Token request returned {}: {}", response.statusCode(), body);
                                        return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, body));
                                    })
                            )
                            .onStatus(HttpStatusCode::is5xxServerError, response ->
                                response.bodyToMono(String.class)
                                    .flatMap(body -> {
                                        log.error("Token server error: {}", body);
                                        return Mono.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY, body));
                                    })
                            )
                            .bodyToMono(TokenResponse.class);
                });
    }






    @Data
    public static class DeviceCodeResponse {

        @JsonProperty("device_code")
        private String deviceCode;

        @JsonProperty("user_code")
        private String userCode;

        @JsonProperty("verification_uri")
        private String verificationUri;

        @JsonProperty("expires_in")
        private Integer expiresIn;

        @JsonProperty("interval")
        private Integer interval;

        @JsonProperty("verification_uri_complete")
        private String verificationUriComplete;
    }


    @Data
    public static class TokenResponse {
        @JsonProperty("access_token")
        private String accessToken;

        @JsonProperty("refresh_token")
        private String refreshToken;

        @JsonProperty("expires_in")
        private int expiresIn;

        @JsonProperty("token_type")
        private String tokenType;
    }
}
