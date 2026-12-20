package com.github.rayman717.util;

import com.github.rayman717.util.log.LogUtil;

import java.util.Queue;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 全局线程池工具类。
 *
 * <p>【为什么要用线程池】
 * 如果每来一个任务就 new Thread()，会有三个问题：
 * 1. 创建/销毁线程要向操作系统申请资源，开销可能比任务本身还大；
 * 2. 线程数量不受控，TCP 客户端一多就可能几千个线程，直接 OOM；
 * 3. 线程没有名字、没有统一异常处理，出问题难排查。
 * 线程池的做法是"提前养一批线程反复用"：任务丢进队列，空闲线程自己来取。
 *
 * <p>【本类有两个池，别搞混】
 * - POOL：通用任务池，边界全部可控（核心 5、最大 20、队列 100、AbortPolicy）。
 *   给 HttpServer 当执行器用（见 getPool），也可以直接 execute(...)。
 * - TCP_CLIENT_POOL：TCP 客户端读线程专用。每个客户端要一个常驻的读线程
 *   （readLine 一直阻塞），这种任务不能用有界队列——线程跑着不结束，队列会被占满。
 *   所以用 cached 池：按需建线程、空闲 60 秒自动回收（JDK 实现特性）。
 *
 * <p>【execute() 的执行顺序，看懂这条就懂线程池】
 * 1. 正在跑的线程 < 核心数(5)   → 直接新建核心线程执行；
 * 2. 核心线程都忙            → 任务进队列排队，最多排 100 个；
 * 3. 队列也满                → 新建临时线程，最多扩到 20 个；
 * 4. 20 个也满了             → 触发拒绝策略（本类是 AbortPolicy，直接抛异常）。
 *
 * <p>【用法】
 * ThreadPoolUtil.execute(() -> { ...任务内容... });  // 提交通用任务
 * ThreadPoolUtil.executeTcp(new ClientHandler(...)); // 提交 TCP 客户端读任务
 * 程序退出前调用 ThreadPoolUtil.shutdown()。
 */
public class ThreadPoolUtil {

    /** 核心线程数：平时保留 5 个线程待命，任务来了立刻能跑，不用现建。 */
    private static final int CORE_POOL_SIZE = 5;

    /** 最大线程数：队列满时可临时扩容，最多到 20 个，防止突发并发被压垮。 */
    private static final int MAXIMUM_POOL_SIZE = 20;

    /** 临时线程空闲多久后销毁（单位秒）：超过核心数的线程空闲 60 秒就回收。 */
    private static final long KEEP_ALIVE = 60L;

    /**
     * 任务队列：核心线程都在忙时，新任务先在这里排队。
     * 容量 100 是缓冲上限——排满 100 个才开始临时加线程；
     * 必须指定容量，否则是无界队列，任务堆积会悄悄把内存撑爆。
     */
    private static final BlockingQueue<Runnable> QUEUE = new LinkedBlockingQueue<>(100);

    /**
     * 线程工厂：负责给线程起名字、设置属性。
     * 命名成 K10-Worker-N，是为了排查问题时（jstack、日志）一眼看出
     * 这是业务线程，而不是匿名的 Thread-7。
     * 两个池共用这个工厂，所以它们的线程名字是一样的。
     */
    private static final ThreadFactory THREAD_FACTORY = new ThreadFactory() {
        /** 线程编号计数器：从 1 开始自增，保证每个线程名字唯一（多线程下要用原子类）。 */
        private final AtomicInteger mCount = new AtomicInteger(1);

        @Override
        public Thread newThread(Runnable r) {
            // 创建线程并命名：K10-Worker-1、K10-Worker-2……
            Thread t = new Thread(r,"K10-Worker-" + mCount.getAndIncrement());
            // daemon=true 表示守护线程：主线程结束时 JVM 不会等它。
            // 副作用是程序退出时，池里还没跑完的任务会被直接丢掉。
            t.setDaemon(true);
            return t;
        }
    };

    /**
     * 真正干活的线程池对象（整个进程只有一个，所以是 static final）。
     *
     * <p>构造参数顺序：核心数、最大数、空闲存活时间、时间单位、队列、线程工厂、拒绝策略。
     * 这里直接 new ThreadPoolExecutor，而不用 Executors.newFixedThreadPool(...)，
     * 是因为那些工厂方法大多用无界队列，任务堆积时会悄悄 OOM；自己 new 能控制每个参数。
     */
    private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(
            CORE_POOL_SIZE,
            MAXIMUM_POOL_SIZE,
            KEEP_ALIVE,
            TimeUnit.SECONDS,
            QUEUE,
            THREAD_FACTORY,
            new ThreadPoolExecutor.AbortPolicy()
    );

    /**
     * TCP 客户端读线程专用池。
     * newCachedThreadPool 的特点：来任务就建新线程（或复用空闲的），空闲 60 秒的线程自动销毁；
     * 没有核心线程、没有队列上限——因为客户端读线程会一直阻塞在 readLine 上不结束，
     * 如果用 POOL 那种"20 线程 + 100 队列"的配置，连上 120 个客户端就会开始拒绝新连接。
     */
    private static final ExecutorService TCP_CLIENT_POOL = Executors.newCachedThreadPool(THREAD_FACTORY);

    /** 提交一个 TCP 客户端读任务（ClientTcpServer 接入新客户端时调用）。 */
    public static void executeTcp(Runnable task){
        TCP_CLIENT_POOL.execute(task);
    }

    /**
     * 提交一个任务到线程池（最常用的入口）。
     *
     * <p>注意 AbortPolicy 的后果：当"20 个线程都在跑 + 队列 100 个也满了"时，
     * execute() 会抛 RejectedExecutionException。
     * 如果任务不能丢（比如上报数据），调用方要么 try-catch 后降级处理，
     * 要么把拒绝策略换成 CallerRunsPolicy（让提交任务的那个线程自己跑）。
     *
     * @param task 要执行的任务（Runnable，也可以用 lambda 写法）
     */
    public static void execute(Runnable task) {
        POOL.execute(task);
    }

    /**
     * 关闭线程池（程序退出前调用）。
     *
     * <p>shutdown() 是"温和关闭"：不再接收新任务，但会把队列里已有的任务执行完；
     * 与之对应的 shutdownNow() 是"立即停止"：中断正在跑的任务并返回没执行的任务。
     * 本方法没有等待任务结束（awaitTermination），调用后如果还有任务在跑，
     * 因为线程是 daemon，JVM 退出时它们会被直接杀掉。
     *
     * <p>注意：这里只关闭了通用池 POOL，TCP_CLIENT_POOL 没有关
     * （它的线程是 daemon，进程退出时会自动被回收）。
     */
    public static void shutdown() {
        POOL.shutdown();
        LogUtil.serverInfo("线程池已关闭", "ThreadPoolUtil");
    }

    /** 给 HttpServer.setExecutor(...) 用：拿到通用池做请求执行器。 */
    public static ThreadPoolExecutor getPool() {return POOL;}

    /** 私有构造方法：工具类不允许 new，所有方法都通过类名直接调用。 */
    private ThreadPoolUtil() {}
}
