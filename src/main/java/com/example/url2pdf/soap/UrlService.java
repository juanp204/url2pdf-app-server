package com.example.url2pdf.soap;

import java.util.UUID;

import com.example.url2pdf.model.Dto;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

@WebService(serviceName = "UrlService")
public interface UrlService {

    @WebMethod
    @WebResult(name = "SubmitResponseDto")
    Dto.SubmitResponseDto submit(@WebParam(name = "userId") UUID userId,
            @WebParam(name = "urls") java.util.List<String> urls) throws Exception;

    @WebMethod
    Dto.RequestStatusResponse status(@WebParam(name = "requestId") UUID requestId) throws Exception;

    // Añadir a la interfaz SOAP (com.example.url2pdf.soap.UrlService)
    @WebMethod
    java.util.List<com.example.url2pdf.model.Dto.FileInfo> listFiles(@WebParam(name = "userId") UUID userId) throws Exception;

    @WebMethod
    com.example.url2pdf.model.Dto.FilePayload downloadFile(@WebParam(name = "fileId") UUID fileId) throws Exception;

}
