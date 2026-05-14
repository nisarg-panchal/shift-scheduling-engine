package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MinimumRestRuleTest {

    private final MinimumRestRule rule = new MinimumRestRule();

    @Test
    @DisplayName("Mon 14-22 followed by Tue 06-14 is an 8h gap → REST_VIOLATION")
    void detectsInsufficientRest() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(14, 0), TestFixtures.monAt(22, 0));
        Shift tue = TestFixtures.shift("shf-tue", TestFixtures.at(1, 6, 0), TestFixtures.at(1, 14, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(mon, tue),
                List.of(TestFixtures.assign("shf-mon", "emp-02"),
                        TestFixtures.assign("shf-tue", "emp-02")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("REST_VIOLATION");
        assertThat(v.affectedEmployeeId()).isEqualTo("emp-02");
        assertThat(v.affectedShiftIds()).containsExactly("shf-mon", "shf-tue");
        assertThat(v.message()).contains("8h");
    }

    @Test
    @DisplayName("Mon 06-14 followed by Tue 02-10 has exactly 12h rest → OK")
    void respectsMinRestExactly() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift tue = TestFixtures.shift("shf-tue", TestFixtures.at(1, 2, 0), TestFixtures.at(1, 10, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(mon, tue),
                List.of(TestFixtures.assign("shf-mon", "emp-02"),
                        TestFixtures.assign("shf-tue", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("exactly 11 hours rest is acceptable (boundary)")
    void elevenHoursIsBoundary() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift tue = TestFixtures.shift("shf-tue", TestFixtures.at(1, 1, 0), TestFixtures.at(1, 9, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(mon, tue),
                List.of(TestFixtures.assign("shf-mon", "emp-02"),
                        TestFixtures.assign("shf-tue", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("10h59 rest fails the boundary")
    void justBelowBoundary() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift mon = TestFixtures.shift("shf-mon", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift tue = TestFixtures.shift("shf-tue", TestFixtures.at(1, 0, 59), TestFixtures.at(1, 9, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(mon, tue),
                List.of(TestFixtures.assign("shf-mon", "emp-02"),
                        TestFixtures.assign("shf-tue", "emp-02")));

        assertThat(rule.evaluate(ctx)).hasSize(1);
    }

    @Test
    @DisplayName("does not double-up with the overlap rule when shifts overlap")
    void overlapDoesNotBecomeRestViolation() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift a = TestFixtures.shift("shf-a", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift b = TestFixtures.shift("shf-b", TestFixtures.monAt(10, 0), TestFixtures.monAt(18, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(a, b),
                List.of(TestFixtures.assign("shf-a", "emp-02"),
                        TestFixtures.assign("shf-b", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }
}
