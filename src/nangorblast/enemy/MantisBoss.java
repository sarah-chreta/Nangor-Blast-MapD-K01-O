package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

public final class MantisBoss extends BossEnemy {
    private final List<AttackPattern> attackPatterns;
    private final Random random;

    private AttackPattern lastPattern;
    private AttackPattern currentPattern;
    private AttackPattern.AttackPlan currentPlan;

    private double warningRemaining;
    private AttackState attackState = AttackState.IDLE;

    private enum AttackState {
        IDLE,
        WARNING,
        READY_TO_RESOLVE
    }

    public MantisBoss(
        Position position,
        double speed,
        int scoreValue,
        Direction direction
    ) {
        this(position, speed, scoreValue, direction, new Random());
    }

    public MantisBoss(
        Position position,
        double speed,
        int scoreValue,
        Direction direction,
        Random random
    ) {
        super(position, 8, speed, scoreValue, direction);

        this.random = Objects.requireNonNull(
            random,
            "random cannot be null"
        );

        this.attackPatterns = List.of(
            new ScytheSwipePattern(),
            new JumpSlamPattern(),
            new SpiderlingPattern(),
            new WallCrawlPattern()
        );
    }

    public synchronized Optional<AttackPattern.AttackPlan> startNextAttack(
        AttackPattern.AttackContext context
    ) {
        Objects.requireNonNull(context, "context cannot be null");

        if (!isAlive()
                || isOnCooldown()
                || attackState != AttackState.IDLE) {
            return Optional.empty();
        }

        int phase = getCurrentPhase();

        AttackPattern.AttackContext snapshot =
            new AttackPattern.AttackContext(
                context.bossPosition(),
                context.bossDirection(),
                context.playerPosition(),
                phase,
                context.freeSpawnPositions(),
                context.wallPath()
            );

        List<AttackPattern> available = new ArrayList<>();

        for (AttackPattern pattern : attackPatterns) {
            if (pattern.canUse(snapshot)) {
                available.add(pattern);
            }
        }

        if (available.isEmpty()) {
            return Optional.empty();
        }

        List<AttackPattern> alternatives = new ArrayList<>();

        for (AttackPattern pattern : available) {
            if (pattern != lastPattern) {
                alternatives.add(pattern);
            }
        }

        List<AttackPattern> choices =
            alternatives.isEmpty() ? available : alternatives;

        currentPattern = choices.get(random.nextInt(choices.size()));
        currentPlan = currentPattern.createPlan(snapshot);

        warningRemaining = currentPattern.durationSeconds(phase);

        if (!Double.isFinite(warningRemaining) || warningRemaining <= 0) {
            clearCurrentAttack();
            throw new IllegalStateException(
                "Attack warning duration must be finite and positive"
            );
        }

        lastPattern = currentPattern;
        attackState = AttackState.WARNING;

        return Optional.of(currentPlan);
    }

    @Override
    public synchronized void update(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds) || deltaSeconds < 0) {
            throw new IllegalArgumentException(
                "deltaSeconds must be finite and non-negative"
            );
        }

        updateBossTimers(deltaSeconds);

        if (!isAlive()) {
            clearCurrentAttack();
            return;
        }

        if (attackState == AttackState.WARNING) {
            warningRemaining = Math.max(
                0,
                warningRemaining - deltaSeconds
            );

            if (warningRemaining == 0) {
                attackState = AttackState.READY_TO_RESOLVE;
            }
        }
    }

    public synchronized boolean isWarning() {
        return attackState == AttackState.WARNING;
    }

    public synchronized boolean isAttackReadyToResolve() {
        return attackState == AttackState.READY_TO_RESOLVE;
    }

    public synchronized double getWarningRemaining() {
        return warningRemaining;
    }

    public synchronized Optional<AttackPattern.AttackPlan> getCurrentPlan() {
        return Optional.ofNullable(currentPlan);
    }

    public synchronized Optional<String> getCurrentPatternName() {
        if (currentPattern == null) {
            return Optional.empty();
        }

        return Optional.of(currentPattern.name());
    }

    public synchronized void completeAttack() {
        if (attackState != AttackState.READY_TO_RESOLVE
                || currentPattern == null) {
            throw new IllegalStateException(
                "There is no attack ready to complete"
            );
        }

        boolean opensVulnerability =
            currentPattern.opensVulnerabilityAfter();

        clearCurrentAttack();
        startAttackCooldown(opensVulnerability);
    }

    private void clearCurrentAttack() {
        currentPattern = null;
        currentPlan = null;
        warningRemaining = 0;
        attackState = AttackState.IDLE;
    }
}
