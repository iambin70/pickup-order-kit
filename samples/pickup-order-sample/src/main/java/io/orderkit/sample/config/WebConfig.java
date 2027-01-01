package io.orderkit.sample.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurerAdapter;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import io.orderkit.sample.web.AdminSessionInterceptor;
import io.orderkit.webguard.AppTokenService;
import io.orderkit.webguard.CsrfInterceptor;
import io.orderkit.webguard.SignedTokenInterceptor;

@Configuration
@EnableWebMvc
@PropertySource("classpath:sample.properties")
@ComponentScan(basePackages = "io.orderkit.sample.web")
public class WebConfig extends WebMvcConfigurerAdapter {

	@Autowired
	private AppTokenService appTokenService;

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
		return new PropertySourcesPlaceholderConfigurer();
	}

	@Bean
	public InternalResourceViewResolver viewResolver() {
		InternalResourceViewResolver resolver = new InternalResourceViewResolver();
		resolver.setPrefix("/WEB-INF/views/");
		resolver.setSuffix(".jsp");
		return resolver;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new AdminSessionInterceptor())
				.addPathPatterns("/admin/**")
				.excludePathPatterns("/admin/login");
		registry.addInterceptor(new CsrfInterceptor())
				.addPathPatterns("/admin/**");
		registry.addInterceptor(new SignedTokenInterceptor(appTokenService))
				.addPathPatterns("/api/**")
				.excludePathPatterns("/api/auth/**");
	}
}
