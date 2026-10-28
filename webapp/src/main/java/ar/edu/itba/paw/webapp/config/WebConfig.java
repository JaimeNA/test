package ar.edu.itba.paw.webapp.config;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import javax.sql.DataSource;
import java.util.Properties;
import javax.persistence.EntityManagerFactory;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.DatabasePopulator;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.jdbc.support.SQLErrorCodeSQLExceptionTranslator;
import org.springframework.dao.annotation.PersistenceExceptionTranslationPostProcessor;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import org.springframework.web.multipart.commons.CommonsMultipartResolver;
import org.springframework.web.servlet.view.JstlView;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.multipart.MultipartResolver;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templateresolver.ITemplateResolver;

import ar.edu.itba.paw.model.AppLocale;
import ar.edu.itba.paw.model.Language;
import ar.edu.itba.paw.webapp.form.validation.CertificateFileValidator;
import ar.edu.itba.paw.webapp.form.validation.ProfilePhotoValidator;
import ar.edu.itba.paw.webapp.i18n.ViewerLocaleContextResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import ar.edu.itba.paw.webapp.interceptor.NotificationsInterceptor;
import ar.edu.itba.paw.webapp.interceptor.VerificationInterceptor;

/**
 * Web layer configuration, and the only place in the repo where the database
 * connection is defined. It runs {@code schema.sql} and {@code data.sql} on
 * startup, both idempotent, so a deploy against an empty database creates
 * every table and its catalogs.
 */
@EnableWebMvc
@EnableTransactionManagement
@EnableAsync
@EnableScheduling
@ComponentScan({
    "ar.edu.itba.paw.webapp.controller",
    "ar.edu.itba.paw.webapp.interceptor",
    "ar.edu.itba.paw.services",
    "ar.edu.itba.paw.persistence"
})
@PropertySource("classpath:application.properties")
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${db.url}")
    private String dbUrl;

    @Value("${db.username}")
    private String dbUsername;

    @Value("${db.password}")
    private String dbPassword;

    @Value("${mail.host}")
    private String mailHost;

    @Value("${mail.port}")
    private int mailPort;

    @Value("${mail.address}")
    private String mailAddress;

    @Value("${mail.from:${mail.address}}")
    private String mailFrom;

    @Value("${mail.password}")
    private String mailPassword;

    @Autowired
    private VerificationInterceptor verificationInterceptor;

    @Autowired
    private NotificationsInterceptor notificationsInterceptor;

    /** The pages an unverified or signed-out visitor can reach: no verification redirect, no bell. */
    private static final String[] PUBLIC_PAGES = {
        "/not-verified",
        "/login",
        "/register",
        "/forgot-password",
        "/reset-password",
        "/send-verification-email",
        "/verification-status",
        "/verify-email",
        "/assets/**"
    };

    /**
     * Static assets, served with {@code Cache-Control: no-cache}: the browser
     * revalidates each one and gets a 304 back while the file has not changed.
     * With no explicit policy the browser is free to invent a freshness window
     * out of the file date, and it invents one per file, so a page can end up
     * running the current script against a days-old copy of a shared helper it
     * calls into - a failure that no amount of reloading the page explains.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("/assets/")
                .setCacheControl(CacheControl.noCache());
    }

    @Bean
    public ViewResolver viewResolver() {
        final InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();

        viewResolver.setViewClass(JstlView.class);
        viewResolver.setPrefix("/WEB-INF/views/");
        viewResolver.setSuffix(".jsp");

        return viewResolver;
    }

    @Bean
    public MessageSource messageSource() {
        final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames("i18n/messages", "i18n/email_messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        // Otherwise an unresolved locale falls back to the server's OS locale
        // instead of the app's own default, so a server redeploy on a
        // different machine would silently change which language users see.
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }

    /**
     * Only ES/EN are negotiated from {@code Accept-Language}: without
     * restricting it, any browser locale (e.g. "fr") would be accepted,
     * persisted on the user and later rejected by {@link AppLocale#fromCode}.
     * The time zone comes along (see {@link ViewerLocaleContextResolver}).
     */
    @Bean
    public LocaleResolver localeResolver() {
        final ViewerLocaleContextResolver resolver = new ViewerLocaleContextResolver();
        resolver.setSupportedLocales(Arrays.asList(
                Locale.forLanguageTag(AppLocale.ES.getCode()),
                Locale.forLanguageTag(AppLocale.EN.getCode())));
        resolver.setDefaultLocale(Locale.forLanguageTag(AppLocale.ES.getCode()));
        return resolver;
    }

    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }
    
    // --- Database beans ---

    @Bean
    public DataSource dataSource() {
        final SimpleDriverDataSource dataSource = new SimpleDriverDataSource();
        dataSource.setDriverClass(org.postgresql.Driver.class);
        dataSource.setUrl(dbUrl);
        dataSource.setUsername(dbUsername); 
        dataSource.setPassword(dbPassword);

        return dataSource;
    }

    /**
     * Created after {@code schema.sql} runs: {@code validate} checks the
     * mappings against tables that must already exist, and never creates or
     * alters them.
     */
    @Bean
    @DependsOn("dataSourceInitializer")
    public LocalContainerEntityManagerFactoryBean entityManagerFactory() {
        final LocalContainerEntityManagerFactoryBean factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setPackagesToScan("ar.edu.itba.paw.model");

        factoryBean.setDataSource(dataSource());
        final HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        // The translator JdbcTemplate uses: a unique violation becomes the same
        // DuplicateKeyException whichever kind of DAO hit it.
        vendorAdapter.getJpaDialect().setJdbcExceptionTranslator(new SQLErrorCodeSQLExceptionTranslator(dataSource()));
        factoryBean.setJpaVendorAdapter(vendorAdapter);

        final Properties properties = new Properties();
        properties.setProperty("hibernate.hbm2ddl.auto", "validate");
        properties.setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQL92Dialect");

        // Si ponen esto en prod, hay tabla!!!
        // properties.setProperty("hibernate.show_sql", "true");
        // properties.setProperty("format_sql", "true");

        factoryBean.setJpaProperties(properties);

        return factoryBean;
    }
    /**
     * Also binds the JDBC connection of each transaction, so the DAOs still on
     * JdbcTemplate join the same transaction as the JPA ones.
     */
    @Bean
    public PlatformTransactionManager transactionManager(final EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }

    /**
     * Translates what a {@code @Repository} throws into Spring's
     * DataAccessException hierarchy, as JdbcTemplate already does on its own:
     * without it a JPA DAO lets Hibernate's exceptions out raw. Class-based
     * proxies keep each DAO injectable by its concrete class.
     */
    @Bean
    public static PersistenceExceptionTranslationPostProcessor persistenceExceptionTranslationPostProcessor() {
        final PersistenceExceptionTranslationPostProcessor postProcessor = new PersistenceExceptionTranslationPostProcessor();
        postProcessor.setProxyTargetClass(true);
        return postProcessor;
    }

    @Bean
    public DataSourceInitializer dataSourceInitializer(final DataSource dataSource) {
        final DataSourceInitializer initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(databasePopulator());
        return initializer;
    }

    /**
     * How far above the forms' own limits the MultipartResolver cuts. Below
     * this, a file that is too big still reaches its validator and comes back
     * as an error on its field, with the rest of the form kept; only a request
     * far beyond anything the forms offer is cut before validation.
     */
    private static final long UPLOAD_LIMIT_MARGIN = 2;

    /**
     * Hard upload limits: without them a huge request is read whole before any
     * validation runs. They sit UPLOAD_LIMIT_MARGIN times above what the forms
     * validate, so an oversized file is a validation error, not this cut. Per
     * file, the largest kind of upload; per request, the most a
     * form can carry: the tutor profile, with a photo and one certificate per
     * language.
     */
    @Bean
    public MultipartResolver multipartResolver() {
        final CommonsMultipartResolver resolver = new CommonsMultipartResolver();
        resolver.setMaxUploadSizePerFile(UPLOAD_LIMIT_MARGIN
                * Math.max(ProfilePhotoValidator.MAX_BYTES, CertificateFileValidator.MAX_BYTES));
        resolver.setMaxUploadSize(UPLOAD_LIMIT_MARGIN
                * (ProfilePhotoValidator.MAX_BYTES + Language.values().length * CertificateFileValidator.MAX_BYTES));
        return resolver;
    }

    private DatabasePopulator databasePopulator() {
        final ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("sql/schema.sql"));
        populator.addScript(new ClassPathResource("sql/data.sql"));
        // data.sql seeds catalog data with accented names (the CABA neighborhoods);
        // read it as UTF-8 instead of the platform default so they are not mangled.
        populator.setSqlScriptEncoding(StandardCharsets.UTF_8.name());
        return populator;
    }

    // --- Email beans ---

    @Bean
    public JavaMailSender getJavaMailSender() {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(mailHost);
        mailSender.setPort(mailPort);
        mailSender.setUsername(mailAddress);
        mailSender.setPassword(mailPassword);

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        // Without this JavaMail builds the MAIL FROM out of the OS user.name@hostname,
        // and on Windows that user may carry accents: Gmail answers 555 5.5.2.
        props.put("mail.from", mailFrom);

        return mailSender;
    }

    @Bean
    public ITemplateResolver thymeleafTemplateResolver() {
        ClassLoaderTemplateResolver templateResolver = new ClassLoaderTemplateResolver();
        templateResolver.setPrefix("mail-templates/");
        templateResolver.setSuffix(".html");
        templateResolver.setTemplateMode("HTML");
        templateResolver.setCharacterEncoding("UTF-8");
        return templateResolver;
    }

    @Bean
    public SpringTemplateEngine thymeleafTemplateEngine(ITemplateResolver templateResolver) {
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(templateResolver);
        templateEngine.setTemplateEngineMessageSource(messageSource());
        return templateEngine;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(verificationInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(PUBLIC_PAGES);
        registry.addInterceptor(notificationsInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(PUBLIC_PAGES);
    }
}
