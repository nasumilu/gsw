package io.nasumilu.gsw;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.provider.Arguments;
import ucar.ma2.IndexIterator;
import ucar.nc2.NetcdfFile;
import ucar.nc2.Variable;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class GSWTestDataSpliterator extends Spliterators.AbstractSpliterator<Arguments> {

    private static final Logger LOG = Logger.getLogger(GSWTestDataSpliterator.class.getName());

    private final double ca;

    private final int lengthCast;
    private final int numCast;

    private int iteration = 0;

    private final IndexIterator expected;
    private final List<IndexIterator> inputs;

    private final double @Nullable[] latitudes;
    private final double @Nullable[] longitudes;

    public GSWTestDataSpliterator(
            int numCast,
            int lengthCast,
            IndexIterator expected,
            double ca,
            List<IndexIterator> inputs,
            double @Nullable[] longitudes,
            double @Nullable[] latitudes) {
        super((long) numCast * lengthCast, Spliterator.SIZED | Spliterator.NONNULL);
        this.numCast = numCast;
        this.lengthCast = lengthCast;
        this.expected = expected;
        this.inputs = inputs;
        this.ca = ca;
        this.longitudes = longitudes;
        this.latitudes = latitudes;

    }

    @Override
    public boolean tryAdvance(Consumer<? super Arguments> action) {
        if (expected.hasNext()) {
            int offset = (iteration / this.lengthCast) % this.numCast;
            DoubleStream.Builder builder = DoubleStream.builder();
            builder.add(expected.getDoubleNext());
            this.inputs.stream().mapToDouble(IndexIterator::getDoubleNext).forEach(builder::add);
            if (null != longitudes) {
                builder.add(longitudes[offset]);
            }

            if (null != latitudes) {
                builder.add(latitudes[offset]);
            }
            builder.add(ca);
            Object[] args = builder.build().boxed().toArray(Object[]::new);
            action.accept(Arguments.of(args));
            this.iteration++;
            return true;
        }
        return false;
    }

    public static class Builder {

        private final NetcdfFile dataset;
        private final int lengthCast;

        private final int numCast;
        private double ca = Double.NaN;
        private IndexIterator expected;

        private double @Nullable[] latitudes = null;
        private double @Nullable[] longitudes = null;
        private final List<IndexIterator> iterators = new ArrayList<>();

        public Builder(NetcdfFile dataset) {
            LOG.info("Builder: " + dataset.getLocation());
            this.dataset = dataset;
            this.lengthCast = Objects.requireNonNull(this.dataset.findDimension("test_cast_length")).getLength();
            this.numCast = Objects.requireNonNull(this.dataset.findDimension("test_cast_number")).getLength();
        }

        private Variable findVariableOrThrow(String name) {
            return Objects.requireNonNull(this.dataset.findVariable(name));
        }

        private Builder withExpected(Variable variable) {
            try {
                this.expected = variable.read().getIndexIterator();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return this;
        }

        public Builder withExpected(String variable) {
            LOG.info("With expected variable: " + variable);
            Variable found = findVariableOrThrow(variable);
            var accuracy = found.findAttribute("computation_accuracy");
            if (accuracy == null || accuracy.getNumericValue() == null) {
                throw new IllegalArgumentException(variable + " has no computation_accuracy attribute");
            }
            this.ca = accuracy.getNumericValue().doubleValue();
            LOG.info("computation_accuracy for " + variable + ": " + this.ca);
            return this.withExpected(found);
        }

        public Builder withInput(String variable) {
            try {
                LOG.info("With input variable: " + variable);
                this.iterators.add(this.findVariableOrThrow(variable).read().getIndexIterator());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return this;
        }

        public Builder withLatitude() {
            try {
                LOG.info("With latitude variable");
                this.latitudes = (double[]) this.findVariableOrThrow("lat_chck_cast").read().copyToNDJavaArray();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return this;
        }

        public Builder withLongitude() {
            try {
                LOG.info("With longitude variable");
                this.longitudes = (double[]) this.findVariableOrThrow("long_chck_cast").read().copyToNDJavaArray();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return this;
        }

        public Builder withLongitudeAndLatitudes() {
            return this.withLongitude().withLatitude();
        }

        public Builder withInputs(String... inputs) {
            Stream.of(inputs).forEach(this::withInput);
            return this;
        }

        public Stream<Arguments> build() {
            if (expected == null) {
                String msg = "The 'expected' iterator must be provided before building.";
                LOG.info(msg);
                throw new IllegalStateException(msg);
            }

            if (Double.isNaN(ca)) {
                String msg = "The expected variable has no numeric computation_accuracy attribute.";
                LOG.info(msg);
                throw new IllegalStateException(msg);
            }

            if (this.iterators.isEmpty()) {
                String msg = "The 'inputs' must be provided before building.";
                LOG.info(msg);
                throw new IllegalStateException(msg);
            }
            return StreamSupport.stream(
                    new GSWTestDataSpliterator(
                            this.numCast,
                            this.lengthCast,
                            expected,
                            ca,
                            iterators,
                            longitudes,
                            latitudes
                    ),
                    false
            );
        }
    }

}
