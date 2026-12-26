package com.ehub.common;

import com.ehub.dto.community.CreateCommentRequest;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.exception.GlobalExceptionHandler;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests the real shared envelope/advice through MVC, without a database or production endpoint. */
class ApiResponseFlowTest {
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new ProbeController(new ProbeService()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void successKeepsHttpStatusSeparateFromApplicationCode() throws Exception {
        mvc.perform(get("/__test/responses/success"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.result.name").value("sample"));
    }

    @Test
    void emptyListIsSuccessfulAndKeepsAnEmptyResult() throws Exception {
        mvc.perform(get("/__test/responses/empty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result").isArray())
                .andExpect(jsonPath("$.result").isEmpty());
    }

    @Test
    void nullResultIsOmittedFromSerializedEnvelope() throws Exception {
        mvc.perform(get("/__test/responses/null"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.result").doesNotExist());
    }

    @Test
    void serviceBusinessExceptionBecomesConfiguredHttpStatusAndEnvelope() throws Exception {
        var code = ErrorCode.CATEGORY_NOT_FOUND;
        mvc.perform(get("/__test/responses/missing"))
                .andExpect(status().is(code.getHttpStatus().value()))
                .andExpect(jsonPath("$.code").value(code.getCode()))
                .andExpect(jsonPath("$.message").value(code.getMessage()))
                .andExpect(jsonPath("$.result").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void baseExceptionPreservesErrorCodeAndMessage() {
        var error = new BaseException(ErrorCode.CATEGORY_NOT_FOUND);
        assertSame(ErrorCode.CATEGORY_NOT_FOUND, error.getErrorCode());
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getMessage(), error.getMessage());
    }

    @Test
    void adviceUsesStatusCodeAndMessageOfEveryDefinedErrorCode() {
        var handler = new GlobalExceptionHandler();
        for (var code : ErrorCode.values()) {
            var response = handler.handleBaseException(new BaseException(code));
            assertEquals(code.getHttpStatus(), response.getStatusCode());
            assertNotNull(response.getBody());
            assertEquals(code.getCode(), response.getBody().code());
            assertEquals(code.getMessage(), response.getBody().message());
            assertNull(response.getBody().result());
        }
    }

    @Test
    void validationErrorMustUseSharedEnvelope() throws Exception {
        mvc.perform(post("/__test/responses/comment")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").isNumber())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void malformedJsonMustUseSharedEnvelope() throws Exception {
        mvc.perform(post("/__test/responses/comment")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").isNumber())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void unexpectedExceptionMustBecome500EnvelopeWithoutLeakingDetails() {
        assertDoesNotThrow(() -> mvc.perform(get("/__test/responses/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").isNumber())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("internal-diagnostic-detail")))));
    }

    static class ProbeService {
        void missing() { throw new BaseException(ErrorCode.CATEGORY_NOT_FOUND); }
        void unexpected() { throw new IllegalStateException("internal-diagnostic-detail"); }
    }

    @RestController
    @RequestMapping("/__test/responses")
    static class ProbeController {
        private final ProbeService service;
        ProbeController(ProbeService service) { this.service = service; }
        @GetMapping("/success")
        ResponseEntity<ApiResponse<Map<String, String>>> success() {
            return ResponseEntity.status(201).body(ApiResponse.success(Map.of("name", "sample")));
        }
        @GetMapping("/empty") ApiResponse<List<String>> empty() { return ApiResponse.success(List.of()); }
        @GetMapping("/null") ApiResponse<Void> noResult() { return ApiResponse.success(null); }
        @GetMapping("/missing") ApiResponse<Void> missing() { service.missing(); return ApiResponse.success(null); }
        @GetMapping("/unexpected") ApiResponse<Void> unexpected() { service.unexpected(); return ApiResponse.success(null); }
        @PostMapping("/comment") ApiResponse<CreateCommentRequest> comment(@Valid @RequestBody CreateCommentRequest request) {
            return ApiResponse.success(request);
        }
    }
}
