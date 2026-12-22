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

import java.util.List;
import java.util.Optional;

import org.jenkinsci.plugins.DependencyCheck.Messages;
import org.jenkinsci.plugins.DependencyCheck.ResultAction;
import org.jenkinsci.plugins.variant.OptionalExtension;

import hudson.model.Run;
import io.jenkins.plugins.echarts.GenericBuildActionIterator.BuildActionIterable;
import io.jenkins.plugins.metrics.model.TileSize;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import io.jenkins.plugins.metrics.model.TrendChartProvider;

/**
 * Provides the trend chart of the findings by severity for the trend dashboard of the Metrics Aggregation plugin. The
 * chart links to the Dependency-Check page of the build.
 *
 * @author Tim Jacomb
 */
@OptionalExtension(requirePlugins = "metrics-aggregation", ordinal = -40)
public class DependencyCheckTrendChartProvider extends TrendChartProvider {

    static final String ID = "dependency-check";

    static final String FINDINGS_ID = "findings";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return Messages.TrendChartProvider_DisplayName();
    }

    @Override
    public List<TrendChartDefinition> createCharts(Run<?, ?> run) {
        ResultAction action = run.getAction(ResultAction.class);
        if (action == null) {
            return List.of();
        }
        BuildActionIterable<ResultAction, ResultAction> history =
                new BuildActionIterable<>(ResultAction.class, action, a -> true, a -> a);
        TrendChartDefinition chart = new TrendChartDefinition(FINDINGS_ID, Messages.TrendChartProvider_Findings(),
                configuration -> new FindingsTrendChart().create(history, configuration))
                .withSize(TileSize.WIDE);
        return List.of(Optional.ofNullable(action.getUrlName()).map(chart::withUrl).orElse(chart));
    }
}
