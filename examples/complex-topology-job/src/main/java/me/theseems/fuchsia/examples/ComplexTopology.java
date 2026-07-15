package me.theseems.fuchsia.examples;

import org.apache.flink.api.common.functions.FilterFunction;
import org.apache.flink.api.common.functions.MapFunction;
import org.apache.flink.api.common.functions.ReduceFunction;
import org.apache.flink.api.java.functions.KeySelector;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.streaming.api.functions.sink.DiscardingSink;
import org.apache.flink.streaming.api.functions.source.ParallelSourceFunction;
import org.apache.flink.streaming.api.functions.source.SourceFunction;
import org.apache.flink.streaming.api.windowing.assigners.TumblingProcessingTimeWindows;
import org.apache.flink.streaming.api.windowing.time.Time;

import java.util.Random;

/**
 * A deliberately wide + deep streaming topology used to stress-test the Fuchsia DAG visualizer.
 * Operator chaining is disabled so every operator becomes its own JobGraph vertex (~33 nodes):
 * 5 parallel branches of 6 operators each, unioned into a 3-operator convergence tail. Branch 2's
 * filter spins on the CPU, so the graph shows live busy (red) and backpressured (gray) coloring.
 *
 * <p>Submit to a running cluster: {@code bin/flink run -d complex-topology-job.jar}
 */
public class ComplexTopology {

  /** Unbounded, parallel source so the job stays RUNNING and the graph shows live throughput. */
  public static class RateSource implements ParallelSourceFunction<Long> {
    private volatile boolean running = true;
    @Override public void run(SourceFunction.SourceContext<Long> ctx) throws Exception {
      Random r = new Random();
      while (running) {
        synchronized (ctx.getCheckpointLock()) { ctx.collect((long) r.nextInt(1000)); }
        Thread.sleep(2);
      }
    }
    @Override public void cancel() { running = false; }
  }

  public static class Plus1 implements MapFunction<Long, Long> {
    @Override public Long map(Long v) { return v + 1; }
  }
  public static class Scale implements MapFunction<Long, Long> {
    @Override public Long map(Long v) { return v * 2; }
  }
  public static class Even implements FilterFunction<Long> {
    @Override public boolean filter(Long v) { return v % 2 == 0; }
  }
  /** Same even-filter, but burns CPU for a few ms per record so this operator shows high "busy"
   *  (and backpressures its upstream). Used to make one node light up red in the visualizer. */
  public static class SpinEven implements FilterFunction<Long> {
    private final long spinNanos;
    public SpinEven(long ms) { this.spinNanos = ms * 1_000_000L; }
    @Override public boolean filter(Long v) {
      long end = System.nanoTime() + spinNanos;
      double x = 0;
      while (System.nanoTime() < end) { x += Math.sqrt(x + 1.2345); }
      if (x == Double.NEGATIVE_INFINITY) System.out.print(""); // keep the JIT from eliding the spin
      return v % 2 == 0;
    }
  }
  public static class Mod5 implements KeySelector<Long, Long> {
    @Override public Long getKey(Long v) { return v % 5; }
  }
  public static class Sum implements ReduceFunction<Long> {
    @Override public Long reduce(Long a, Long b) { return a + b; }
  }

  public static void main(String[] args) throws Exception {
    StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
    env.disableOperatorChaining();
    env.setParallelism(2);

    int branches = 5;
    DataStream<Long> merged = null;
    for (int b = 0; b < branches; b++) {
      DataStream<Long> src = env.addSource(new RateSource()).name("source-" + b);
      DataStream<Long> norm = src.map(new Plus1()).name("normalize-" + b);
      // Branch 2's even-filter spins on the CPU, so "filter-even-2" runs hot (red) and backpressures
      // source-2 / normalize-2 (gray) — to see the load coloring in action.
      FilterFunction<Long> evenFn = (b == 2) ? new SpinEven(3) : new Even();
      DataStream<Long> even = norm.filter(evenFn).name("filter-even-" + b);
      DataStream<Long> scaled = even.map(new Scale()).name("scale-" + b);
      SingleOutputStreamOperator<Long> agg = scaled
          .keyBy(new Mod5())
          .window(TumblingProcessingTimeWindows.of(Time.seconds(5)))
          .reduce(new Sum()).name("window-sum-" + b);
      DataStream<Long> emit = agg.map(new Plus1()).name("emit-" + b);
      merged = (merged == null) ? emit : merged.union(emit);
    }

    SingleOutputStreamOperator<Long> globalMap = merged.map(new Scale()).name("global-merge");
    SingleOutputStreamOperator<Long> globalAgg = globalMap
        .keyBy(new Mod5())
        .window(TumblingProcessingTimeWindows.of(Time.seconds(10)))
        .reduce(new Sum()).name("global-window-sum");
    globalAgg.addSink(new DiscardingSink<Long>()).name("discard-sink");

    env.execute("demo-complex-topology");
  }
}
