package com.flightcentre.scheduling.rules;

import com.flightcentre.scheduling.domain.Employee;
import com.flightcentre.scheduling.domain.Shift;
import com.flightcentre.scheduling.support.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SkillMatchRuleTest {

    private final SkillMatchRule rule = new SkillMatchRule();

    @Test
    @DisplayName("employee missing a required skill triggers SKILL_MISMATCH")
    void detectsMissingSkill() {
        Employee carol = TestFixtures.employee("emp-03", "Carol",
                20, Set.of("FIRST_AID"),
                TestFixtures.weekdayWindows(LocalTime.MIN, LocalTime.MAX));
        Shift forklift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                2, Set.of("FORKLIFT_CERTIFIED"));

        var ctx = TestFixtures.context(
                List.of(carol),
                List.of(forklift),
                List.of(TestFixtures.assign("shf-01", "emp-03")));

        List<Violation> violations = rule.evaluate(ctx);
        assertThat(violations).hasSize(1);
        Violation v = violations.get(0);
        assertThat(v.rule()).isEqualTo("SKILL_MISMATCH");
        assertThat(v.affectedEmployeeId()).isEqualTo("emp-03");
        assertThat(v.affectedShiftIds()).containsExactly("shf-01");
        assertThat(v.message()).contains("FORKLIFT_CERTIFIED");
    }

    @Test
    @DisplayName("employee with exactly the required skill passes")
    void allSkillsPresent() {
        Employee bob = TestFixtures.employee("emp-02", "Bob",
                40, Set.of("FORKLIFT_CERTIFIED"),
                TestFixtures.weekdayWindows(LocalTime.MIN, LocalTime.MAX));
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                2, Set.of("FORKLIFT_CERTIFIED"));

        var ctx = TestFixtures.context(
                List.of(bob),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-02")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("shift with no required skills accepts anyone")
    void emptyRequiredSkillsAcceptsAnyone() {
        Employee alice = TestFixtures.employee("emp-01", "Alice",
                40, Set.of(),
                TestFixtures.weekdayWindows(LocalTime.MIN, LocalTime.MAX));
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                1, Set.of());

        var ctx = TestFixtures.context(
                List.of(alice),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-01")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }

    @Test
    @DisplayName("employee with superset of skills passes")
    void supersetPasses() {
        Employee eva = TestFixtures.employee("emp-05", "Eva",
                40, Set.of("FORKLIFT_CERTIFIED", "FIRST_AID", "SUPERVISOR"),
                TestFixtures.weekdayWindows(LocalTime.MIN, LocalTime.MAX));
        Shift shift = TestFixtures.shift("shf-01", TestFixtures.SCHEDULE_ID,
                TestFixtures.monAt(6, 0), TestFixtures.monAt(14, 0),
                1, Set.of("FORKLIFT_CERTIFIED"));

        var ctx = TestFixtures.context(
                List.of(eva),
                List.of(shift),
                List.of(TestFixtures.assign("shf-01", "emp-05")));

        assertThat(rule.evaluate(ctx)).isEmpty();
    }
}
