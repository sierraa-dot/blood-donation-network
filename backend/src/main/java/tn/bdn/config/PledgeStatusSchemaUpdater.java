package tn.bdn.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PledgeStatusSchemaUpdater implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public PledgeStatusSchemaUpdater(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("ALTER TABLE donation_pledges DROP CONSTRAINT IF EXISTS donation_pledges_status_check");
        jdbcTemplate.execute("ALTER TABLE donation_pledges ADD CONSTRAINT donation_pledges_status_check "
                + "CHECK (status IN ('COMMITTED', 'WITHDRAWN', 'FULFILLED', 'CANCELLED', 'NO_SHOW'))");
    }
}
