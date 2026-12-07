package com.salesflow.config;

import com.salesflow.service.BusinessException;
import com.salesflow.service.ForbiddenException;
import com.salesflow.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ModelAndView forbidden(ForbiddenException e) {
        return new ModelAndView("error/403", "message", e.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView notFound(NotFoundException e) {
        return new ModelAndView("error/404", "message", e.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView business(BusinessException e) {
        return new ModelAndView("error/4xx", "message", e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ModelAndView tooLarge(MaxUploadSizeExceededException e) {
        return new ModelAndView("error/4xx", "message", "The uploaded file is too large.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView generic(Exception e, HttpServletRequest req) {
        if (e instanceof org.springframework.web.ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            ModelAndView mv = new ModelAndView(er.getStatusCode().value() == 404 ? "error/404" : "error/4xx", "message", "The request could not be processed.");
            mv.setStatus(er.getStatusCode());
            return mv;
        }
        if (e instanceof org.springframework.beans.TypeMismatchException) {
            ModelAndView mv = new ModelAndView("error/4xx", "message", "A request value was not in the expected format.");
            mv.setStatus(HttpStatus.BAD_REQUEST);
            return mv;
        }
        log.error("Unhandled error on {} {}", req.getMethod(), req.getRequestURI(), e);
        ModelAndView mv = new ModelAndView("error/5xx", "message", "Something went wrong. The error has been logged.");
        mv.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        return mv;
    }
}
