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

import static org.assertj.core.api.Assertions.assertThat;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import hudson.ExtensionList;
import hudson.FilePath;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import io.jenkins.plugins.metrics.model.TrendChartProvider;
import java.util.List;
import net.sf.json.JSONObject;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/*
 * The trend chart of the findings in the trend dashboard of the Metrics Aggregation plugin.
 */
@WithJenkins
class DependencyCheckTrendChartProviderTest {

    @Test
    void createsTrendOfFindingsBySeverity(JenkinsRule j) throws Exception {
        WorkflowJob job = j.jenkins.createProject(WorkflowJob.class, "p");
        job.setDefinition(new CpsFlowDefinition("echo 'no results'", true));
        j.buildAndAssertSuccess(job);

        DependencyCheckTrendChartProvider provider = ExtensionList.lookupSingleton(DependencyCheckTrendChartProvider.class);
        assertThat(ExtensionList.lookup(TrendChartProvider.class)).contains(provider);
        assertThat(provider.createCharts(job.getLastBuild())).isEmpty();

        FilePath report = j.jenkins.getWorkspaceFor(job).child("dependency-check-report.xml");
        report.copyFrom(DependencyCheckTrendChartProviderTest.class.getResourceAsStream(
                "/org/jenkinsci/plugins/DependencyCheck/parser/dependency-check-report.xml"));
        job.setDefinition(new CpsFlowDefinition("node { dependencyCheckPublisher() }", true));
        for (int i = 0; i < 3; i++) {
            j.buildAndAssertSuccess(job);
        }

        List<TrendChartDefinition> charts = provider.createCharts(job.getLastBuild());
        assertThat(charts).hasSize(1);
        TrendChartDefinition chart = charts.get(0);
        assertThat(chart.getId()).isEqualTo("findings");
        assertThat(chart.getUrl()).contains("dependency-check-findings");

        JSONObject model = JSONObject.fromObject(chart.createModel(new ChartModelConfiguration()));
        List<Object> buildNumbers = model.getJSONArray("buildNumbers");
        assertThat(buildNumbers).containsExactly(2, 3, 4);
        List<Object> series = model.getJSONArray("series");
        assertThat(series).hasSize(5);
        assertThat(series.stream().map(s -> ((JSONObject) s).getString("name")))
                .containsExactlyInAnyOrder("Critical", "High", "Medium", "Low", "Unassigned");
    }
}
