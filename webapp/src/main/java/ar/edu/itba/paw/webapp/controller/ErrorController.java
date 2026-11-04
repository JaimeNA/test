package ar.edu.itba.paw.webapp.controller;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class ErrorController {

    /**
     * web.xml sends every 400 here, which is what a malformed parameter ends up
     * as once Spring fails to convert it. Without this handler that dispatch
     * finds nothing and the container answers its own raw 404 page instead.
     */
    @RequestMapping("/400")
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ModelAndView badRequest() {
        final ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorCode", "400");
        mav.addObject("errorMessageCode", "error.400.message");
        mav.addObject("errorDescriptionCode", "error.400.description");
        return mav;
    }

    @RequestMapping("/404")
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ModelAndView notFound() {
        final ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorCode", "404");
        mav.addObject("errorMessageCode", "error.404.message");
        mav.addObject("errorDescriptionCode", "error.404.description");
        return mav;
    }

    @RequestMapping("/403")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ModelAndView forbidden() {
        final ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorCode", "403");
        mav.addObject("errorMessageCode", "error.403.message");
        mav.addObject("errorDescriptionCode", "error.403.description");
        return mav;
    }

    @RequestMapping("/405")
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ModelAndView methodNotAllowed() {
        final ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorCode", "403");
        mav.addObject("errorMessageCode", "error.403.message");
        mav.addObject("errorDescriptionCode", "error.403.description");
        return mav;
    }

    @RequestMapping("/500")
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ModelAndView internalServerError() {
        final ModelAndView mav = new ModelAndView("error");
        mav.addObject("errorCode", "500");
        mav.addObject("errorMessageCode", "error.500.message");
        mav.addObject("errorDescriptionCode", "error.500.description");
        return mav;
    }
}