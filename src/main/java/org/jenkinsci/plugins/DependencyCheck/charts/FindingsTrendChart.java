/*
 * This file is part of Dependency-Check Jenkins plugin.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jenkinsci.plugins.DependencyCheck.charts;

import java.util.stream.Stream;

import org.jenkinsci.plugins.DependencyCheck.ResultAction;

import edu.hm.hafner.echarts.BuildResult;
import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.LineSeries;
import edu.hm.hafner.echarts.LineSeries.FilledMode;
import edu.hm.hafner.echarts.LineSeries.StackedMode;
import edu.hm.hafner.echarts.LinesChartModel;
import edu.hm.hafner.echarts.LinesDataSet;

/**
 * Creates the model of the trend chart of the findings by severity: one line per severity.
 *
 * @author Tim Jacomb
 */
public class FindingsTrendChart {

    /**
     * Creates the model of the chart.
     *
     * @param results the results of the builds, starting with the newest build
     * @param configuration the configuration of the chart
     * @return the model of the chart
     */
    public LinesChartModel create(Iterable<? extends BuildResult<ResultAction>> results,
            ChartModelConfiguration configuration) {
        SeverityDistributionSeriesBuilder builder = new SeverityDistributionSeriesBuilder();
        LinesDataSet lineModel = builder.createDataSet(configuration, results);
        LinesChartModel chart = new LinesChartModel(lineModel);
        Stream.of(SeverityThrendChart.values()).forEach(severity -> {
            LineSeries lineSeries = new LineSeries(severity.getLineSeriesName(), severity.getColor(), StackedMode.SEPARATE_LINES, FilledMode.LINES);
            lineSeries.addAll(lineModel.getSeries(severity.getLineSeriesName()));
            chart.addSeries(lineSeries);
        });
        chart.setDomainAxisItemName("vulnerabilities");
        return chart;
    }
}
