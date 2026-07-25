package org.macedo.utils.api.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/**
 * Configuração que integra o {@link MessageSource} do Spring ao Bean Validation.
 *
 * <p>Com isso, anotações como {@code @NotBlank(message = "{chave}")} e
 * {@code @Size(message = "{chave}")} resolvem mensagens i18n automaticamente
 * a partir dos arquivos {@code messages*.properties}.</p>
 */
@Configuration
public class I18nValidationConfig {

    @Bean
    public LocalValidatorFactoryBean validator(MessageSource messageSource) {
        LocalValidatorFactoryBean bean = new LocalValidatorFactoryBean();
        bean.setValidationMessageSource(messageSource);
        return bean;
    }
}
