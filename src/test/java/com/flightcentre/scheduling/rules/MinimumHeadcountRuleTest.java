package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Severity;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MinimumHeadcountRuleTest {

    private final MinimumHeadcountRule rule = new MinimumHeadcountRule();

    @Test
    @DisplayName("shift requiring 2 but with only 1 assignment is UNDERSTAFFED (WARNING)")
    void detectsUnderstaffed() {
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                2, Set.of());

        var ctx = TestFixtures.context(
                List.of(TestFixtures.anyEmployee("emp-02")),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-02")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("UNDERSTAFFED");
        assertThat(v.severity()).isEqualTo(Severity.WARNING);
        assertThat(v.affectedEmployeeId()).isNull();
        assertThat(v.affectedShiftIds()).containsExactly("shf-01");
    }

    @Test
    @DisplayName("fully-staffed shift has no UNDERSTAFFED warning")
    void fullyStaffedNoWarning() {
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                2, Set.of());

        var ctx = TestFixtures.context(
                List.of(TestFixtures.anyEmployee("emp-02"), TestFixtures.anyEmployee("emp-04")),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-02"),
                        TestFixtures.assign("shf-01", "emp-04")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("zero assignments on a 2-headcount shift still produces a single warning")
    void zeroAssignmentsStillFlagged() {
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                2, Set.of());

        var ctx = TestFixtures.context(List.of(), List.of(shift), List.of());

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).message()).contains("0");
    }

    @Test
    @DisplayName("over-staffing is not flagged (rule only triggers on under-)")
    void overstaffedIgnored() {
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                1, Set.of());

        var ctx = TestFixtures.context(
                List.of(TestFixtures.anyEmployee("emp-02"), TestFixtures.anyEmployee("emp-04")),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-02"),
                        TestFixtures.assign("shf-01", "emp-04")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }
}
