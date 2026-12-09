package org.delcom.ifs25004springbootfreelanceflow.config;

import org.delcom.ifs25004springbootfreelanceflow.adapter.ai.*;
import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.*;
import org.delcom.ifs25004springbootfreelanceflow.framework.auth.PasswordHasher;
import org.delcom.ifs25004springbootfreelanceflow.usecase.*;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** Composition root: satu-satunya tempat yang merakit semua layer. */
@Configuration
public class AppConfig {
    @Bean Clock clock() { return Clock.systemDefaultZone(); }
    @Bean IPasswordHasher passwordHasher() { return new PasswordHasher(); }
    @Bean SchemaInitializer schemaInitializer(JdbcTemplate j) { SchemaInitializer s = new SchemaInitializer(j); s.init(); return s; }

    @Bean IUserRepository userRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Users(j); }
    @Bean IClientRepository clientRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Clients(j); }
    @Bean IProjectRepository projectRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Projects(j); }
    @Bean IMilestoneRepository milestoneRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Milestones(j); }
    @Bean IInvoiceRepository invoiceRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Invoices(j); }
    @Bean IPaymentRepository paymentRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Payments(j); }
    @Bean IExpenseRepository expenseRepository(JdbcTemplate j, SchemaInitializer s) { return new JdbcRepositories.Expenses(j); }

    @Bean IFreelanceAiService aiService(@Value("${OPENAI_ENDPOINT:}") String endpoint, @Value("${OPENAI_KEY:}") String key,
                                        @Value("${OPENAI_MODEL:gpt-4o-mini}") String model) {
        if (key.isBlank() || endpoint.isBlank()) return new InMemoryFreelanceAiService();
        return new OpenAiFreelanceAiService(new JdkHttpSender(), endpoint, key, model);
    }

    @Bean AuthUseCase authUseCase(IUserRepository u, IPasswordHasher h) { return new AuthUseCase(u, h); }
    @Bean ClientUseCase clientUseCase(IClientRepository c) { return new ClientUseCase(c); }
    @Bean ProjectUseCase projectUseCase(IProjectRepository p, IMilestoneRepository m) { return new ProjectUseCase(p, m); }
    @Bean InvoiceUseCase invoiceUseCase(IInvoiceRepository i, IPaymentRepository p, Clock c) { return new InvoiceUseCase(i, p, c); }
    @Bean PaymentUseCase paymentUseCase(IPaymentRepository p, InvoiceUseCase i, Clock c) { return new PaymentUseCase(p, i, c); }
    @Bean ExpenseUseCase expenseUseCase(IExpenseRepository e, Clock c) { return new ExpenseUseCase(e, c); }
    @Bean AiUseCase aiUseCase(IFreelanceAiService ai) { return new AiUseCase(ai); }
    @Bean RadarUseCase radarUseCase(IClientRepository c, IProjectRepository p, IInvoiceRepository i, IPaymentRepository pay,
                                    IExpenseRepository e, InvoiceUseCase iu, Clock clock) {
        return new RadarUseCase(c, p, i, pay, e, iu, clock);
    }

    /** Seed admin dari ROOT_USERNAME / ROOT_PASSWORD / ROOT_NAME. */
    @Bean ApplicationRunner seedRoot(AuthUseCase auth, @Value("${ROOT_USERNAME:\"AdminTest123\"}") String username,
                                     @Value("${ROOT_PASSWORD:}") String password, @Value("${ROOT_NAME:Administrator}") String name) {
        return args -> { if (!password.isBlank()) auth.seedRoot(username, name, password); };
    }
}
