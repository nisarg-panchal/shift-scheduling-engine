package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NoOverlapRuleTest {

    private final NoOverlapRule rule = new NoOverlapRule();

    @Test
    @DisplayName("emits OVERLAP for two overlapping shifts assigned to the same employee")
    void detectsOverlap() {
        Employee alice = TestFixtures.anyEmployee("emp-01");
        Shift s1 = TestFixtures.shift("shf-a", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift s2 = TestFixtures.shift("shf-b", TestFixtures.monAt(8, 0), TestFixtures.monAt(16, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(s1, s2),
                List.of(TestFixtures.assign("shf-a", "emp-01"),
                        TestFixtures.assign("shf-b", "emp-01")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("OVERLAP");
        assertThat(v.affectedEmployeeId()).isEqualTo("emp-01");
        assertThat(v.affectedShiftIds()).containsExactlyInAnyOrder("shf-a", "shf-b");
    }

    @Test
    @DisplayName("does NOT flag back-to-back shifts that only touch at the boundary")
    void noOverlapForTouchingShifts() {
        Employee bob = TestFixtures.anyEmployee("emp-02");
        Shift s1 = TestFixtures.shift("shf-a", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift s2 = TestFixtures.shift("shf-b", TestFixtures.monAt(14, 0), TestFixtures.monAt(22, 0));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(s1, s2),
                List.of(TestFixtures.assign("shf-a", "emp-02"),
                        TestFixtures.assign("shf-b", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("does NOT flag overlapping shifts assigned to different employees")
    void differentEmployeesOK() {
        Employee a = TestFixtures.anyEmployee("emp-01");
        Employee b = TestFixtures.anyEmployee("emp-02");
        Shift s1 = TestFixtures.shift("shf-a", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift s2 = TestFixtures.shift("shf-b", TestFixtures.monAt(8, 0), TestFixtures.monAt(16, 0));

        var ctx = TestFixtures.context(
                List.of(a, b),
                List.of(s1, s2),
                List.of(TestFixtures.assign("shf-a", "emp-01"),
                        TestFixtures.assign("shf-b", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("three overlapping shifts produce three pairwise violations")
    void multipleOverlaps() {
        Employee alice = TestFixtures.anyEmployee("emp-01");
        Shift s1 = TestFixtures.shift("shf-a", TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0));
        Shift s2 = TestFixtures.shift("shf-b", TestFixtures.monAt(8, 0), TestFixtures.monAt(16, 0));
        Shift s3 = TestFixtures.shift("shf-c", TestFixtures.monAt(10, 0), TestFixtures.monAt(18, 0));

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(s1, s2, s3),
                List.of(TestFixtures.assign("shf-a", "emp-01"),
                        TestFixtures.assign("shf-b", "emp-01"),
                        TestFixtures.assign("shf-c", "emp-01")));

        assertThat(rule.evaluate(ctx)).hasSize(3);
    }
}
