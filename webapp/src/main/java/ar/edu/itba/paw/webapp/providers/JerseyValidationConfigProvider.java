package ar.edu.itba.paw.webapp.providers;

import javax.ws.rs.ext.Provider;
import javax.ws.rs.ext.ContextResolver;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.hibernate.validator.messageinterpolation.ResourceBundleMessageInterpolator;
import org.springframework.validation.beanvalidation.MessageSourceResourceBundleLocator;
import org.glassfish.jersey.server.validation.ValidationConfig;
import org.springframework.stereotype.Component;

import ar.edu.itba.paw.model.dto.ErrorDTO;

@Provider
@Component 
public class JerseyValidationConfigProvider implements ContextResolver<ValidationConfig> {

    private final MessageSource messageSource;

    @Autowired
    public JerseyValidationConfigProvider(final MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @Override
    public ValidationConfig getContext(Class<?> type) {
        final ValidationConfig validationConfig = new ValidationConfig();

        validationConfig.messageInterpolator(new ResourceBundleMessageInterpolator(
            new MessageSourceResourceBundleLocator(messageSource)));

        return validationConfig;
    }
}