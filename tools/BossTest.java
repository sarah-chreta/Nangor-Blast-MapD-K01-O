import java.util.*;
import java.util.function.Predicate;
import nangorblast.core.*;
import nangorblast.enemy.*;
import nangorblast.entity.Player;
import nangorblast.map.*;


public class BossTest {
    static int pass = 0, fail = 0;
    static void check(String n, boolean ok, String d) {
        System.out.println((ok ? "  LULUS  " : "  GAGAL  ") + n + "   " + d);
        System.out.flush();
        if (ok) pass++; else fail++;
    }

    public static void main(String[] args) throws Exception {
        GameMap map = MapLoader.load("config/map_d.txt");
        Position bossSpawn = map.getBossSpawn();
        Position playerPos = new Position(7, 5);
        final double DT = 0.05;

        MantisBoss boss = new MantisBoss(bossSpawn, 1.2, 500, Direction.LEFT, new Random(42));

        Set<String> polaTerlihat = new LinkedHashSet<>();
        List<Double> durasiWarning = new ArrayList<>();
        List<Double> jendelaRentan = new ArrayList<>();
        Set<String> polaMembukaRentan = new LinkedHashSet<>();

        double waktu = 0, warningMulai = -1, rentanMulai = -1;
        boolean warningLalu = false, rentanLalu = false;
        String polaAktif = null;

        for (int step = 0; step < 1600; step++) {    // 80 detik
            boss.update(DT);

            if (boss.isAttackReadyToResolve()) {
                boss.getCurrentPlan().ifPresent(plan ->
                        plan.bossDestination().ifPresent(boss::setPosition));
                polaAktif = boss.getCurrentPatternName().orElse(null);
                boss.completeAttack();
            } else if (!boss.isWarning() && !boss.isOnCooldown()) {
                boss.startNextAttack(context(boss, map, playerPos));
                boss.getCurrentPatternName().ifPresent(polaTerlihat::add);
            }

            boolean w = boss.isWarning();
            if (w && !warningLalu) warningMulai = waktu;
            if (!w && warningLalu && warningMulai >= 0) durasiWarning.add(waktu - warningMulai);
            warningLalu = w;

            boolean r = boss.isVulnerable();
            if (r && !rentanLalu) {
                rentanMulai = waktu;
                if (polaAktif != null) polaMembukaRentan.add(polaAktif);
            }
            if (!r && rentanLalu && rentanMulai >= 0) jendelaRentan.add(waktu - rentanMulai);
            rentanLalu = r;

            waktu += DT;
        }

        check("F05.3.5 keempat pola Mantis terpakai",
              polaTerlihat.size() == 4, polaTerlihat.toString());
        check("F05.3.1 Warning berlangsung 1 detik",
              !durasiWarning.isEmpty()
              && durasiWarning.stream().allMatch(d -> Math.abs(d - 1.0) < 0.12),
              ringkas(durasiWarning));
        check("F05.3.1 boss sempat rentan", !jendelaRentan.isEmpty(),
              jendelaRentan.size() + " jendela");
        check("F05.3.1 jendela rentan 4 detik",
              jendelaRentan.stream().allMatch(d -> Math.abs(d - 4.0) < 0.15),
              ringkas(jendelaRentan));
        check("F05.3.5 Spiderling tidak membuka kerentanan",
              !polaMembukaRentan.contains("Spiderling"), polaMembukaRentan.toString());

        // ---------- Fase 2 ----------
        MantisBoss b2 = new MantisBoss(bossSpawn, 1.2, 500, Direction.LEFT, new Random(3));
        check("F05.3 fase 1 saat health penuh", b2.getCurrentPhase() == 1, "hp=" + b2.getHealth());

        long sid = 1;
        for (int step = 0; step < 4000 && b2.getHealth() > 4; step++) {
            b2.update(DT);
            if (b2.isAttackReadyToResolve()) b2.completeAttack();
            else if (!b2.isWarning() && !b2.isOnCooldown()) {
                b2.startNextAttack(context(b2, map, playerPos));
            }
            if (b2.isVulnerable()) b2.takeDamage(1, sid++);
        }
        check("F05.3 fase 2 saat health setengah",
              b2.getCurrentPhase() == 2, "hp=" + b2.getHealth() + " fase=" + b2.getCurrentPhase());

        // ---------- Pumped Bomb 2 damage ----------
        MantisBoss b3 = new MantisBoss(bossSpawn, 1.2, 500, Direction.LEFT, new Random(11));
        for (int step = 0; step < 4000 && !b3.isVulnerable(); step++) {
            b3.update(DT);
            if (b3.isAttackReadyToResolve()) b3.completeAttack();
            else if (!b3.isWarning() && !b3.isOnCooldown()) {
                b3.startNextAttack(context(b3, map, playerPos));
            }
        }
        int hp = b3.getHealth();
        b3.takeDamage(2, 9991L);
        check("F05.3.1 Pumped Bomb memberi 2 damage ke boss rentan",
              b3.getHealth() == hp - 2, hp + " -> " + b3.getHealth());

        // ---------- Anti damage ganda pada player ----------
        Player p = new Player(new Position(1, 1));
        p.takeDamage(1, 555L);
        int setelah = p.getLives();
        p.takeDamage(1, 555L);
        check("F01.2.2 satu aktivasi hanya mengurangi satu nyawa",
              p.getLives() == setelah && setelah == 2, "3 -> " + p.getLives());
        check("F01.2.2 player kebal setelah terluka", p.isInvulnerable(), "");
        for (int i = 0; i < 40; i++) p.update(0.05);
        check("F01.2.2 kebal berakhir setelah 1,5 detik", !p.isInvulnerable(), "");

        System.out.println();
        System.out.println("HASIL BOSS: " + pass + " lulus, " + fail + " gagal");
        System.out.flush();
        System.exit(fail == 0 ? 0 : 1);
    }

    static AttackPattern.AttackContext context(MantisBoss boss, GameMap map, Position player) {
        Predicate<Position> kosong = p -> false;
        List<Position> free = new ArrayList<>();
        for (Direction d : Direction.values()) {
            Position n = boss.getPosition().step(d);
            if (map.isWalkable(n) && !n.equals(player)) free.add(n);
        }
        List<Position> wall = new ArrayList<>();
        Position cur = boss.getPosition();
        for (int i = 0; i < 5; i++) {
            Position n = cur.step(Direction.LEFT);
            if (!map.isWalkable(n)) break;
            cur = n;
            wall.add(cur);
        }
        return new AttackPattern.AttackContext(
                boss.getPosition(), boss.getDirection(), player,
                boss.getCurrentPhase(), free, wall);
    }

    static String ringkas(List<Double> xs) {
        if (xs.isEmpty()) return "(kosong)";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(5, xs.size()); i++) sb.append(String.format("%.2f ", xs.get(i)));
        return sb.toString().trim() + "  (" + xs.size() + " kali)";
    }
}
