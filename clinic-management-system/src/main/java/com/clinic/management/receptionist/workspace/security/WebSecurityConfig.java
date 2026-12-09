package com.clinic.management.receptionist.workspace.security;

import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registers the Receptionist interceptor for every /receptionist/** page. */
@Configuration
public class WebSecurityConfig implements WebMvcConfigurer {

    private final ReceptionistRepository receptionistRepository;

    public WebSecurityConfig(ReceptionistRepository receptionistRepository) {
        this.receptionistRepository = receptionistRepository;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(receptionistRepository)).addPathPatterns("/receptionist/**");
    }
}
