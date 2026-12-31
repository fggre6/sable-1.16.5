package dev.ryanhcode.sable.test;

import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import org.joml.Quaterniond;
import org.joml.Vector2i;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 测试观测组件：把每个子世界（ServerSubLevel）的"创建 / 运动 / 消失"数据写成半结构化 JSON。
 *
 * 文件：{@code <游戏目录>/.sable/motion/<name>.json}（每子世界一个文件，文件名=子世界名，空名/重名有兜底）。
 * 结构（schema = sable-motion/v2）：
 * <pre>
 * {
 *   "schema": "sable-motion/v2",
 *   "name": "platform1", "subLevelId": "<uuid>", "dimension": "minecraft:overworld",
 *   "created": {
 *     "added":     { 创建瞬间（SubLevelObserver.onSubLevelAdded）的状态快照 } | null,
 *     "firstTick": { 首次采样 tick 的状态快照 } | null
 *   },
 *   "removed": { 消失时状态快照 + reason/aliveTicks/samples } | null,
 *   "motion": {
 *     "windowTicks": 600,
 *     "columns": ["tick","gameTime","x","y","z","qw","qx","qy","qz","vx","vy","vz",
 *                 "ax","ay","az","wx","wy","wz","speed","angSpeed","mass","bminy","bmaxy","stopped","tracking"],
 *     "samples": [[...每 tick 一行...]],
 *     "summary": { 窗口内派生统计：dy/yMin/yMax/vyMin/vyMax/speedMax/yMonotonicDown/... }
 *   }
 * }
 * </pre>
 * 状态快照字段：tick/gameTime/name/id/runtimeId/dimension/plotX/plotY、
 * container{originX,originZ,logPlotSize,logSideLength,loadedCount}、
 * pose{x,y,z,qw,qx,qy,qz,rpx,rpy,rpz,scale}、velocity{vx,vy,vz,wx,wy,wz}、
 * bounds{minX,minY,minZ,maxX,maxY,maxZ}、mass{self,inverse,comX,comY,comZ}、
 * plot{centerChunkX,centerChunkZ,chunkMin*,chunkMax*,loadedChunks,centerX/Y/Z,bboxMin*,bboxMax*}、
 * tracking、stopped、splitFrom。
 *
 * 行为：每 tick 采样（滚动 600 tick）；每 10 tick 重写一次文件（写入 tmp 再原子 move）；
 * 创建/消失时立即写一次；新服务端实例清空旧文件；子世界消失后文件保留。所有异常吞掉。
 */
public final class SubLevelMotionRecorder {

    public static final String SCHEMA = "sable-motion/v2";
    /** 滚动窗口：保留最近多少个 tick 的样本（600 tick = 30 秒）。 */
    public static final int WINDOW_TICKS = 600;
    private static final int FLUSH_TICKS = 10;
    private static final int STALE_TICKS = 400;
    /** 每个子世界文件里保留的最近碰撞事件条数（滚动）。 */
    private static final int COLLISION_WINDOW = 100;
    private static final Path DIR = Paths.get(".sable", "motion");

    private static final String[] COLUMNS = {
            "tick", "gameTime", "x", "y", "z", "qw", "qx", "qy", "qz",
            "vx", "vy", "vz", "ax", "ay", "az", "wx", "wy", "wz",
            "speed", "angSpeed", "mass", "bminy", "bmaxy", "stopped", "tracking"
    };

    private static final Map<String, Track> TRACKS = new LinkedHashMap<>();
    private static final Map<String, String> FILE_OWNERS = new HashMap<>();
    private static final Set<SubLevelContainer> OBSERVED =
            Collections.newSetFromMap(new IdentityHashMap<SubLevelContainer, Boolean>());
    private static long tick = 0L;
    private static MinecraftServer lastServer = null;

    private static final SubLevelObserver OBSERVER = new SubLevelObserver() {
        @Override
        public void onSubLevelAdded(final SubLevel subLevel) {
            if (subLevel instanceof ServerSubLevel) {
                onAdded((ServerSubLevel) subLevel);
            }
        }

        @Override
        public void onSubLevelRemoved(final SubLevel subLevel, final SubLevelRemovalReason reason) {
            if (subLevel instanceof ServerSubLevel) {
                onRemoved((ServerSubLevel) subLevel, reason);
            }
        }
    };

    private SubLevelMotionRecorder() {
    }

    /** 注册入口：SableForge 构造中 {@code forgeBus.addListener(SubLevelMotionRecorder::onServerTick)} */
    public static void onServerTick(final TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        final MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        try {
            if (server != lastServer) {
                lastServer = server;
                tick = 0L;
                TRACKS.clear();
                FILE_OWNERS.clear();
                OBSERVED.clear();
                resetDir();
            }
            tick++;

            for (final ServerWorld level : server.getAllLevels()) {
                final SubLevelContainer container = SubLevelContainer.getContainer(level);
                if (container == null) {
                    continue;
                }
                if (OBSERVED.add(container)) {
                    try {
                        container.addObserver(OBSERVER);
                    } catch (Throwable ignored) {
                    }
                }
                for (final SubLevel raw : container.getAllSubLevels()) {
                    if (!(raw instanceof ServerSubLevel)) {
                        continue;
                    }
                    final ServerSubLevel subLevel = (ServerSubLevel) raw;
                    if (subLevel.isRemoved()) {
                        continue;
                    }
                    try {
                        final String key = keyOf(subLevel);
                        Track track = TRACKS.get(key);
                        if (track == null) {
                            track = createTrack(key, subLevel);
                            TRACKS.put(key, track);
                        }
                        track.sample(subLevel, tick);
                    } catch (Throwable ignored) {
                    }
                }
            }

            if (tick % 100L == 0L) {
                TRACKS.entrySet().removeIf(e -> tick - e.getValue().lastTick > STALE_TICKS);
            }
            if (tick % FLUSH_TICKS == 0L) {
                for (final Track track : TRACKS.values()) {
                    track.flush();
                }
            }
        } catch (Throwable t) {
            // 观测组件绝不能影响游戏本体
        }
    }

    // ---------- 观察者回调 ----------

    private static void onAdded(final ServerSubLevel subLevel) {
        try {
            final String key = keyOf(subLevel);
            Track track = TRACKS.get(key);
            if (track == null) {
                track = createTrack(key, subLevel);
                TRACKS.put(key, track);
            }
            if (track.addedJson == null) {
                track.addedJson = addedSnapshot(subLevel);
                track.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void onRemoved(final ServerSubLevel subLevel, final SubLevelRemovalReason reason) {
        try {
            final Track track = TRACKS.get(keyOf(subLevel));
            if (track == null) {
                return;
            }
            if (track.removedJson == null) {
                track.removedJson = removalSnapshot(subLevel, reason, tick, track);
                track.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------- 碰撞事件（由 RapierPhysicsPipeline.processCollisionEffects 调用） ----------

    /**
     * 由 {@code RapierPhysicsPipeline.processCollisionEffects()} 在每条原始碰撞事件（Rapier contact force event，
     * 阈值 force>=0.1）上调用一次。a/b 任一可为 null（表示静态世界/地形）；localPoint 为碰撞体本地坐标，
     * 内部按子世界 pose 转成全局坐标后写入各子世界文件的 {@code collisions.events}。
     */
    public static void onCollision(final ServerSubLevel a, final Vector3d localPointA,
                                   final ServerSubLevel b, final Vector3d localPointB,
                                   final double force) {
        try {
            final Track ta = a != null ? ensureTrack(a) : null;
            final Track tb = b != null ? ensureTrack(b) : null;
            if (ta == null && tb == null) {
                return;
            }
            final double[] ga = globalPoint(a, localPointA);
            final double[] gb = globalPoint(b, localPointB);
            final long gameTime = a != null ? a.getLevel().getGameTime()
                    : (b != null ? b.getLevel().getGameTime() : 0L);
            final String nameA = ta != null ? ta.fileName : "world";
            final String nameB = tb != null ? tb.fileName : "world";
            final long idA = a != null ? a.getRuntimeId() : -1L;
            final long idB = b != null ? b.getRuntimeId() : -1L;
            if (ta != null) {
                ta.addCollision(collisionJson(tick, gameTime, nameB, idB, force, ga, gb), nameB, force, tick, gameTime);
            }
            if (tb != null) {
                tb.addCollision(collisionJson(tick, gameTime, nameA, idA, force, gb, ga), nameA, force, tick, gameTime);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Track ensureTrack(final ServerSubLevel subLevel) {
        final String key = keyOf(subLevel);
        Track track = TRACKS.get(key);
        if (track == null) {
            track = createTrack(key, subLevel);
            TRACKS.put(key, track);
        }
        return track;
    }

    /** localPoint → 全局坐标：有子世界则按 pose（quaternion + position）变换；null（世界/地形）按原值。 */
    private static double[] globalPoint(final ServerSubLevel sl, final Vector3d local) {
        double x = local.x, y = local.y, z = local.z;
        if (sl != null) {
            try {
                final Pose3d pose = sl.logicalPose();
                final Vector3d v = new Vector3d(local);
                pose.orientation().transform(v).add(pose.position());
                x = v.x;
                y = v.y;
                z = v.z;
            } catch (Throwable ignored) {
            }
        }
        return new double[]{x, y, z};
    }

    private static String collisionJson(final long t, final long gt, final String other, final long otherId,
                                        final double force, final double[] pa, final double[] pb) {
        return new J().open()
                .integer("tick", t).integer("gameTime", gt)
                .str("other", other).integer("otherId", otherId)
                .num("force", force)
                .num("ax", pa[0]).num("ay", pa[1]).num("az", pa[2])
                .num("bx", pb[0]).num("by", pb[1]).num("bz", pb[2])
                .close().done();
    }

    // ---------- 文件与命名 ----------

    private static String keyOf(final ServerSubLevel subLevel) {
        final UUID id = subLevel.getUniqueId();
        return id != null ? id.toString() : "rt-" + subLevel.getRuntimeId();
    }

    private static Track createTrack(final String key, final ServerSubLevel subLevel) {
        final String rawName = subLevel.getName();
        final boolean provisional = rawName == null || rawName.trim().isEmpty();
        final String base = provisional
                ? "unnamed-rt" + subLevel.getRuntimeId()
                : sanitizeFileName(rawName, "unnamed-rt" + subLevel.getRuntimeId());
        final String candidate = allocateFileName(key, base);
        final Track track = new Track(key, candidate, subLevel, provisional);
        SubLevelDebugLog.log("SABLE-MOTION", "recording sub-level '%s' (id=%s) -> %s",
                candidate, key, DIR.resolve(candidate + ".json").toAbsolutePath());
        return track;
    }

    /** 在 FILE_OWNERS 中为 key 分配一个不冲突的文件名（重名追加 -2/-3…）。 */
    private static String allocateFileName(final String key, final String base) {
        String candidate = base;
        int n = 2;
        while (FILE_OWNERS.containsKey(candidate.toLowerCase(Locale.ROOT))
                && !FILE_OWNERS.get(candidate.toLowerCase(Locale.ROOT)).equals(key)) {
            candidate = base + "-" + (n++);
        }
        FILE_OWNERS.put(candidate.toLowerCase(Locale.ROOT), key);
        return candidate;
    }

    private static void resetDir() {
        try {
            Files.createDirectories(DIR);
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(DIR, "*.json")) {
                for (final Path p : stream) {
                    Files.deleteIfExists(p);
                }
            }
            SubLevelDebugLog.log("SABLE-MOTION", "motion dir ready: %s", DIR.toAbsolutePath());
        } catch (IOException ignored) {
        }
    }

    private static String sanitizeFileName(final String raw, final String fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        String s = raw.trim().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        s = s.replaceAll("\\.+$", "");
        if (s.isEmpty()) {
            return fallback;
        }
        if (s.length() > 60) {
            s = s.substring(0, 60);
        }
        final String upper = s.toUpperCase(Locale.ROOT);
        if (upper.equals("CON") || upper.equals("PRN") || upper.equals("AUX") || upper.equals("NUL")
                || upper.matches("COM[1-9]") || upper.matches("LPT[1-9]")) {
            s = "_" + s;
        }
        return s;
    }

    // ---------- JSON 构造辅助 ----------

    private static final class J {
        final StringBuilder sb = new StringBuilder(1024);
        private boolean first = true;

        J open() {
            sb.append('{');
            first = true;
            return this;
        }

        private void sep(final String k) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(k).append("\":");
        }

        J num(final String k, final double v) {
            sep(k);
            appendNum(sb, v);
            return this;
        }

        J integer(final String k, final long v) {
            sep(k);
            sb.append(v);
            return this;
        }

        J str(final String k, final String v) {
            sep(k);
            if (v == null) {
                sb.append("null");
            } else {
                sb.append('"').append(escape(v)).append('"');
            }
            return this;
        }

        J bool(final String k, final boolean v) {
            sep(k);
            sb.append(v);
            return this;
        }

        J raw(final String k, final String json) {
            sep(k);
            sb.append(json == null ? "null" : json);
            return this;
        }

        J close() {
            sb.append('}');
            return this;
        }

        String done() {
            return sb.toString();
        }
    }

    private static String escape(final String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static void appendNum(final StringBuilder sb, final double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            sb.append('0');
            return;
        }
        final double rounded = Math.round(value * 10000.0) / 10000.0;
        if (rounded == (long) rounded && Math.abs(rounded) < 1.0E15) {
            sb.append((long) rounded).append(".0");
        } else {
            sb.append(rounded);
        }
    }

    // ---------- 状态快照（创建 / 消失共用） ----------

    private static void appendState(final J j, final ServerSubLevel sl, final long curTick) {
        j.integer("tick", curTick);
        try {
            j.integer("gameTime", sl.getLevel().getGameTime());
        } catch (Throwable ignored) {
        }
        j.str("name", sl.getName());
        j.str("id", sl.getUniqueId() == null ? null : sl.getUniqueId().toString());
        try {
            j.integer("runtimeId", sl.getRuntimeId());
        } catch (Throwable ignored) {
        }
        try {
            j.str("dimension", sl.getLevel().dimension().location().toString());
        } catch (Throwable ignored) {
        }
        try {
            j.integer("plotX", sl.getPlotX());
            j.integer("plotY", sl.getPlotY());
        } catch (Throwable ignored) {
        }
        try {
            final SubLevelContainer c = SubLevelContainer.getContainer(sl.getLevel());
            if (c != null) {
                final Vector2i origin = c.getOrigin();
                j.raw("container", new J().open()
                        .integer("originX", origin.x).integer("originZ", origin.y)
                        .integer("logPlotSize", c.getLogPlotSize())
                        .integer("logSideLength", c.getLogSideLength())
                        .integer("loadedCount", c.getLoadedCount())
                        .close().done());
            }
        } catch (Throwable ignored) {
        }
        try {
            final Pose3d p = sl.logicalPose();
            final Vector3d pos = p.position();
            final Quaterniond q = p.orientation();
            final Vector3d rp = p.rotationPoint();
            final Vector3d sc = p.scale();
            j.raw("pose", new J().open()
                    .num("x", pos.x).num("y", pos.y).num("z", pos.z)
                    .num("qw", q.w).num("qx", q.x).num("qy", q.y).num("qz", q.z)
                    .num("rpx", rp.x).num("rpy", rp.y).num("rpz", rp.z)
                    .num("scale", sc.x)
                    .close().done());
        } catch (Throwable ignored) {
        }
        try {
            final Vector3d v = sl.latestLinearVelocity;
            final Vector3d w = sl.latestAngularVelocity;
            j.raw("velocity", new J().open()
                    .num("vx", v.x).num("vy", v.y).num("vz", v.z)
                    .num("wx", w.x).num("wy", w.y).num("wz", w.z)
                    .close().done());
        } catch (Throwable ignored) {
        }
        try {
            final BoundingBox3dc b = sl.boundingBox();
            j.raw("bounds", new J().open()
                    .num("minX", b.minX()).num("minY", b.minY()).num("minZ", b.minZ())
                    .num("maxX", b.maxX()).num("maxY", b.maxY()).num("maxZ", b.maxZ())
                    .close().done());
        } catch (Throwable ignored) {
        }
        try {
            final MassTracker self = sl.getSelfMassTracker();
            if (self != null) {
                final J m = new J().open().num("self", self.getMass()).num("inverse", self.getInverseMass());
                try {
                    final Vector3dc com = self.getCenterOfMass();
                    if (com != null) {
                        m.num("comX", com.x()).num("comY", com.y()).num("comZ", com.z());
                    }
                } catch (Throwable ignored) {
                }
                j.raw("mass", m.close().done());
            }
        } catch (Throwable ignored) {
        }
        try {
            final LevelPlot plot = sl.getPlot();
            if (plot != null) {
                final J pj = new J().open();
                try {
                    final ChunkPos cc = plot.getCenterChunk();
                    final ChunkPos cmin = plot.getChunkMin();
                    final ChunkPos cmax = plot.getChunkMax();
                    pj.integer("centerChunkX", cc.x).integer("centerChunkZ", cc.z)
                            .integer("chunkMinX", cmin.x).integer("chunkMinZ", cmin.z)
                            .integer("chunkMaxX", cmax.x).integer("chunkMaxZ", cmax.z)
                            .integer("loadedChunks", plot.getLoadedChunks().size());
                } catch (Throwable ignored) {
                }
                try {
                    final BlockPos cb = plot.getCenterBlock();
                    pj.integer("centerX", cb.getX()).integer("centerY", cb.getY()).integer("centerZ", cb.getZ());
                } catch (Throwable ignored) {
                }
                try {
                    final BoundingBox3ic pb = plot.getBoundingBox();
                    pj.integer("bboxMinX", pb.minX()).integer("bboxMinY", pb.minY()).integer("bboxMinZ", pb.minZ())
                            .integer("bboxMaxX", pb.maxX()).integer("bboxMaxY", pb.maxY()).integer("bboxMaxZ", pb.maxZ());
                } catch (Throwable ignored) {
                }
                j.raw("plot", pj.close().done());
            }
        } catch (Throwable ignored) {
        }
        try {
            j.integer("tracking", sl.getTrackingPlayers().size());
        } catch (Throwable ignored) {
        }
        try {
            j.bool("stopped", sl.getLastNetworkedStopped());
        } catch (Throwable ignored) {
        }
        try {
            j.str("splitFrom", sl.getSplitFromSubLevel() == null ? null : sl.getSplitFromSubLevel().toString());
        } catch (Throwable ignored) {
        }
    }

    private static String addedSnapshot(final ServerSubLevel sl) {
        final J j = new J().open();
        appendState(j, sl, tick);
        return j.close().done();
    }

    private static String removalSnapshot(final ServerSubLevel sl, final SubLevelRemovalReason reason,
                                          final long curTick, final Track track) {
        final J j = new J().open();
        appendState(j, sl, curTick);
        j.str("reason", reason == null ? "UNKNOWN" : reason.name());
        j.integer("aliveTicks", curTick - track.firstSeenTick);
        j.integer("samples", track.samples.size());
        return j.close().done();
    }

    // ---------- 每子世界的跟踪状态 ----------

    private static final class Track {
        private final String key;
        private String fileName;
        private boolean provisionalName;
        private final UUID uuid;
        private final Deque<double[]> samples = new ArrayDeque<>();
        private String addedJson;
        private String firstTickJson;
        private String removedJson;
        private final long firstSeenTick;
        private long lastTick = 0L;
        private double prevVx = 0.0, prevVy = 0.0, prevVz = 0.0;
        private boolean hasPrevVel = false;
        private String dimension = "minecraft:overworld";
        private double updatedGameTime = 0.0;
        private final Deque<String> collisionEvents = new ArrayDeque<>();
        private final Map<String, Integer> collisionOthers = new LinkedHashMap<>();
        private double collisionMaxForce = 0.0;
        private long collisionLastTick = 0L;
        private long collisionLastGT = 0L;
        private int collisionTotal = 0;

        private void addCollision(final String eventJson, final String other, final double force,
                                  final long t, final long gt) {
            this.collisionEvents.addLast(eventJson);
            while (this.collisionEvents.size() > COLLISION_WINDOW) {
                this.collisionEvents.removeFirst();
            }
            this.collisionTotal++;
            final Integer prev = this.collisionOthers.get(other);
            this.collisionOthers.put(other, prev == null ? 1 : prev + 1);
            if (force > this.collisionMaxForce) {
                this.collisionMaxForce = force;
            }
            this.collisionLastTick = t;
            this.collisionLastGT = gt;
        }

        private String collisionsJson() {
            final StringBuilder sb = new StringBuilder(2048);
            sb.append("{\"windowEvents\":").append(COLLISION_WINDOW);
            sb.append(",\"totalSinceCreate\":").append(this.collisionTotal);
            sb.append(",\"maxForce\":");
            appendNum(sb, this.collisionMaxForce);
            sb.append(",\"lastTick\":").append(this.collisionLastTick);
            sb.append(",\"lastGameTime\":").append(this.collisionLastGT);
            sb.append(",\"others\":{");
            boolean first = true;
            for (final Map.Entry<String, Integer> e : this.collisionOthers.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append('"').append(escape(e.getKey())).append("\":").append(e.getValue());
            }
            sb.append("},\"events\":[");
            boolean firstEv = true;
            for (final String ev : this.collisionEvents) {
                if (!firstEv) {
                    sb.append(',');
                }
                firstEv = false;
                sb.append(ev);
            }
            sb.append("]}");
            return sb.toString();
        }

        private Track(final String key, final String fileName, final ServerSubLevel subLevel, final boolean provisionalName) {
            this.key = key;
            this.fileName = fileName;
            this.provisionalName = provisionalName;
            this.uuid = subLevel.getUniqueId();
            this.firstSeenTick = tick;
        }

        /**
         * onSubLevelAdded 发生时名字还没设置（spawn 命令先 allocate 再 setName），
         * 所以先用 unnamed-rt<id> 落盘；等首次采样时名字已就位，则把文件改成子世界名字。
         */
        private void upgradeNameIfNeeded(final ServerSubLevel subLevel) {
            if (!this.provisionalName) {
                return;
            }
            final String n = subLevel.getName();
            if (n == null || n.trim().isEmpty()) {
                return;
            }
            final String old = this.fileName;
            final String oldLow = old.toLowerCase(Locale.ROOT);
            if (this.key.equals(FILE_OWNERS.get(oldLow))) {
                FILE_OWNERS.remove(oldLow);
            }
            final String fresh = allocateFileName(this.key, sanitizeFileName(n, old));
            this.fileName = fresh;
            this.provisionalName = false;
            try {
                Files.deleteIfExists(DIR.resolve(old + ".json"));
                Files.deleteIfExists(DIR.resolve("." + old + ".tmp"));
            } catch (IOException ignored) {
            }
            SubLevelDebugLog.log("SABLE-MOTION", "renamed motion file '%s' -> '%s' (name set after add)", old, fresh);
        }

        private void sample(final ServerSubLevel subLevel, final long currentTick) {
            this.lastTick = currentTick;
            try {
                this.upgradeNameIfNeeded(subLevel);
                final Pose3d pose = subLevel.logicalPose();
                final Vector3d p = pose.position();
                final Quaterniond q = pose.orientation();
                final Vector3d lv = subLevel.latestLinearVelocity;
                final Vector3d av = subLevel.latestAngularVelocity;
                double mass = 0.0;
                try {
                    if (subLevel.getSelfMassTracker() != null) {
                        mass = subLevel.getSelfMassTracker().getMass();
                    }
                } catch (Throwable ignored) {
                }
                double bminy = 0.0, bmaxy = 0.0;
                try {
                    final BoundingBox3dc b = subLevel.boundingBox();
                    bminy = b.minY();
                    bmaxy = b.maxY();
                } catch (Throwable ignored) {
                }
                double stopped = 0.0, tracking = 0.0;
                try {
                    stopped = subLevel.getLastNetworkedStopped() ? 1.0 : 0.0;
                } catch (Throwable ignored) {
                }
                try {
                    tracking = subLevel.getTrackingPlayers().size();
                } catch (Throwable ignored) {
                }

                final double ax = this.hasPrevVel ? (lv.x - this.prevVx) : 0.0;
                final double ay = this.hasPrevVel ? (lv.y - this.prevVy) : 0.0;
                final double az = this.hasPrevVel ? (lv.z - this.prevVz) : 0.0;
                this.prevVx = lv.x;
                this.prevVy = lv.y;
                this.prevVz = lv.z;
                this.hasPrevVel = true;

                final double speed = Math.sqrt(lv.x * lv.x + lv.y * lv.y + lv.z * lv.z);
                final double angSpeed = Math.sqrt(av.x * av.x + av.y * av.y + av.z * av.z);

                this.dimension = subLevel.getLevel().dimension().location().toString();
                this.updatedGameTime = subLevel.getLevel().getGameTime();

                if (this.firstTickJson == null) {
                    this.firstTickJson = addedSnapshot(subLevel);
                }

                this.samples.addLast(new double[]{
                        (double) currentTick, this.updatedGameTime,
                        p.x, p.y, p.z,
                        q.w, q.x, q.y, q.z,
                        lv.x, lv.y, lv.z,
                        ax, ay, az,
                        av.x, av.y, av.z,
                        speed, angSpeed, mass, bminy, bmaxy, stopped, tracking
                });
                while (this.samples.size() > WINDOW_TICKS) {
                    this.samples.removeFirst();
                }
            } catch (Throwable ignored) {
            }
        }

        private void flush() {
            try {
                Files.createDirectories(DIR);
                final StringBuilder sb = new StringBuilder(8192);
                sb.append("{\"schema\":\"").append(SCHEMA).append('"');
                sb.append(",\"name\":\"").append(escape(this.fileName)).append('"');
                sb.append(",\"subLevelId\":\"").append(this.uuid != null ? this.uuid : "").append('"');
                sb.append(",\"dimension\":\"").append(escape(this.dimension)).append('"');
                sb.append(",\"created\":{\"added\":").append(this.addedJson == null ? "null" : this.addedJson)
                        .append(",\"firstTick\":").append(this.firstTickJson == null ? "null" : this.firstTickJson).append('}');
                sb.append(",\"removed\":").append(this.removedJson == null ? "null" : this.removedJson);
                sb.append(",\"motion\":{\"windowTicks\":").append(WINDOW_TICKS);
                sb.append(",\"updatedGameTime\":").append((long) this.updatedGameTime);
                sb.append(",\"columns\":[");
                for (int i = 0; i < COLUMNS.length; i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append('"').append(COLUMNS[i]).append('"');
                }
                sb.append("],\"samples\":[");
                boolean first = true;
                for (final double[] row : this.samples) {
                    if (!first) {
                        sb.append(',');
                    }
                    first = false;
                    sb.append('[');
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) {
                            sb.append(',');
                        }
                        appendNum(sb, row[i]);
                    }
                    sb.append(']');
                }
                sb.append("],\"summary\":").append(this.summaryJson()).append('}');
                sb.append(",\"collisions\":").append(this.collisionsJson()).append('}').append('\n');

                final Path target = DIR.resolve(this.fileName + ".json");
                final Path tmp = DIR.resolve("." + this.fileName + ".tmp");
                Files.write(tmp, sb.toString().getBytes(StandardCharsets.UTF_8));
                try {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicUnsupported) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Throwable ignored) {
            }
        }

        /** 从当前窗口样本派生的小结，AI 直接读它即可判断趋势，无需读 samples。 */
        private String summaryJson() {
            final int n = this.samples.size();
            if (n == 0) {
                return new J().open().integer("samples", 0).close().done();
            }
            double yFirst = 0, yLast = 0, yMin = Double.MAX_VALUE, yMax = -Double.MAX_VALUE;
            double vyFirst = 0, vyLast = 0, vyMin = Double.MAX_VALUE, vyMax = -Double.MAX_VALUE, vySum = 0;
            double speedMax = 0, xMin = Double.MAX_VALUE, xMax = -Double.MAX_VALUE, zMin = Double.MAX_VALUE, zMax = -Double.MAX_VALUE;
            double tickFirst = 0, tickLast = 0, gtFirst = 0, gtLast = 0, massLast = 0, stoppedLast = 0, trackingLast = 0;
            boolean yDown = true;
            double prevY = 0;
            boolean firstRow = true;
            for (final double[] r : this.samples) {
                tickLast = r[0];
                gtLast = r[1];
                final double x = r[2], y = r[3], z = r[4];
                final double vy = r[10];
                final double speed = r[18];
                final double mass = r[20];
                if (firstRow) {
                    tickFirst = r[0];
                    gtFirst = r[1];
                    yFirst = y;
                    vyFirst = vy;
                    firstRow = false;
                } else if (y >= prevY) {
                    yDown = false;
                }
                prevY = y;
                yLast = y;
                vyLast = vy;
                if (y < yMin) yMin = y;
                if (y > yMax) yMax = y;
                if (vy < vyMin) vyMin = vy;
                if (vy > vyMax) vyMax = vy;
                vySum += vy;
                if (speed > speedMax) speedMax = speed;
                if (x < xMin) xMin = x;
                if (x > xMax) xMax = x;
                if (z < zMin) zMin = z;
                if (z > zMax) zMax = z;
                massLast = mass;
                stoppedLast = r[23];
                trackingLast = r[24];
            }
            return new J().open()
                    .integer("samples", n)
                    .num("tickFirst", tickFirst).num("tickLast", tickLast)
                    .num("gameTimeFirst", gtFirst).num("gameTimeLast", gtLast)
                    .num("yFirst", yFirst).num("yLast", yLast).num("dy", yLast - yFirst)
                    .num("yMin", yMin).num("yMax", yMax)
                    .num("vyFirst", vyFirst).num("vyLast", vyLast).num("vyMin", vyMin).num("vyMax", vyMax)
                    .num("vyAvg", vySum / n)
                    .num("speedMax", speedMax)
                    .num("xSpan", xMax - xMin).num("zSpan", zMax - zMin)
                    .bool("yMonotonicDown", yDown)
                    .num("massLast", massLast)
                    .num("stoppedLast", stoppedLast)
                    .num("trackingLast", trackingLast)
                    .close().done();
        }
    }
}
