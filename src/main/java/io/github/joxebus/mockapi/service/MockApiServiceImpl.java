package io.github.joxebus.mockapi.service;

import static io.github.joxebus.mockapi.common.Constants.HEADER_AUTH;
import static io.github.joxebus.mockapi.common.Constants.NOT_FOUND_CODE;
import static io.github.joxebus.mockapi.common.Constants.PATH_MOCK_API_LENGTH;
import static io.github.joxebus.mockapi.common.Constants.SLASH;
import static io.github.joxebus.mockapi.common.Constants.YAML_EXT;
import static io.github.joxebus.mockapi.utils.MappingUtils.mapApiConfigurationToApiResponse;
import static io.github.joxebus.mockapi.utils.MappingUtils.mapYamlFileToApiConfiguration;

import java.nio.charset.StandardCharsets;

import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import io.github.joxebus.mockapi.model.ApiConfiguration;
import io.github.joxebus.mockapi.model.ApiResponse;
import io.github.joxebus.mockapi.model.FileResponse;
import io.github.joxebus.mockapi.model.ResponseError;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class MockApiServiceImpl implements MockApiService {

    private FileService fileService;

    public MockApiServiceImpl(FileService fileService) {
        this.fileService = fileService;
    }

    @Override
    public ApiResponse getMockApiOperation(HttpServletRequest request) {
        // The request URI is still percent-encoded, while API and operation names are stored as typed
        String uri = request.getRequestURI().substring(PATH_MOCK_API_LENGTH);
        uri = UriUtils.decode(uri.startsWith(SLASH) ? uri.substring(1) : uri, StandardCharsets.UTF_8);
        log.info("Start request for URI: {}", uri);
        String method = request.getMethod();
        String authorization = request.getHeader(HEADER_AUTH);
        int separator = uri.indexOf(SLASH);
        String fileName = separator < 0 ? uri : uri.substring(0, separator);
        String operationName = separator < 0 ? "" : uri.substring(separator + 1);
        FileResponse fileResponse = fileService.download(fileName+YAML_EXT);
        ApiResponse apiResponse = null;
        if(fileResponse.isSuccess()) {
            ApiConfiguration apiConfiguration = mapYamlFileToApiConfiguration(fileResponse.getFile());
            apiResponse = mapApiConfigurationToApiResponse(apiConfiguration, operationName, method, authorization);
        } else {
            String message = String.format("Configuration not found for URI [%s]", request.getRequestURI());
            log.warn(message);
            apiResponse = new ApiResponse();
            apiResponse.setStatusCode(NOT_FOUND_CODE);
            apiResponse.setBody(ResponseError.newError(message));
        }
        log.info("Finish request for URI: {} with response: {}", uri, apiResponse);
        return apiResponse;
    }

}
