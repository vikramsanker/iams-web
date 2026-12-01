package com.iams.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

/** An upload over the size limit is refused before any controller runs; send the user back with a message. */
@ControllerAdvice
public class UploadLimitAdvice {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void tooLarge(HttpServletRequest request, HttpServletResponse response) throws IOException {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", "That upload is too large. NC evidence files can be up to 10 MB each and SOP documents up to 25 MB.");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String target = path.matches("/car/\\d+/.*") ? path.replaceAll("^(/car/\\d+)/.*$", "$1")
                : path.startsWith("/sop-manage") ? "/sop-manage" : "/";
        RequestContextUtils.saveOutputFlashMap(target, request, response);
        response.sendRedirect(request.getContextPath() + target);
    }
}
