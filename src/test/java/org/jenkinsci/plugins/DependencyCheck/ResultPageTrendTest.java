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
package org.jenkinsci.plugins.DependencyCheck;

import static org.assertj.core.api.Assertions.assertThat;

import hudson.FilePath;
import hudson.model.Run;
import hudson.model.User;
import java.util.Map;
import jenkins.model.experimentalflags.UserExperimentalFlagsProperty;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/*
 * The Dependency-Check page of a build shows the trend of the job, with the classic pages and with the new pages. With
 * the new build page, the page is a tab of the build: it has the bar of the build instead of the side panel.
 */
@WithJenkins
class ResultPageTrendTest {

    private static final String TREND = "Dependency-Check Trend";

    private JenkinsRule j;

    private WorkflowJob job;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        User.getById("classic", true);
        User.getById("alice", true)
                .addProperty(new UserExperimentalFlagsProperty(
                        Map.of("new-job-page.flag", "true", "new-build-page.flag", "true")));

        job = j.jenkins.createProject(WorkflowJob.class, "p");
        FilePath report = j.jenkins.getWorkspaceFor(job).child("dependency-check-report.xml");
        report.copyFrom(ResultPageTrendTest.class.getResourceAsStream("parser/dependency-check-report.xml"));
        job.setDefinition(new CpsFlowDefinition("node { dependencyCheckPublisher() }", true));
        j.buildAndAssertSuccess(job);
    }

    @Test
    void resultPageShowsTrendWithNewPages() throws Exception {
        j.buildAndAssertSuccess(job);
        assertThat(resultPage("alice", job.getLastBuild())).contains(TREND).contains("echarts-trend");
    }

    @Test
    void resultPageShowsTrendWithClassicPages() throws Exception {
        j.buildAndAssertSuccess(job);
        assertThat(resultPage("classic", job.getLastBuild())).contains(TREND).contains("echarts-trend");
    }

    @Test
    void resultPageOfOnlyResultHasNoTrend() throws Exception {
        assertThat(resultPage("alice", job.getLastBuild())).doesNotContain(TREND).doesNotContain("echarts-trend");
    }

    @Test
    void resultPageIsTabOfBuildWithNewBuildPage() throws Exception {
        j.buildAndAssertSuccess(job);
        HtmlPage page = resultHtmlPage("alice", job.getLastBuild());
        assertThat(page.querySelectorAll(".app-build-bar")).isNotEmpty();
        assertThat(page.querySelectorAll("#side-panel")).isEmpty();
        assertThat(page.querySelectorAll(".dependency-check-trend")).isNotEmpty();
        assertThat(page.querySelectorAll("#findings-table")).isNotEmpty();
    }

    @Test
    void resultPageOfOnlyResultHasNoTrendCard() throws Exception {
        HtmlPage page = resultHtmlPage("alice", job.getLastBuild());
        assertThat(page.querySelectorAll(".app-build-bar")).isNotEmpty();
        assertThat(page.querySelectorAll(".dependency-check-trend")).isEmpty();
        assertThat(page.querySelectorAll(".jenkins-card")).isEmpty();
        assertThat(page.querySelectorAll("#findings-table")).isNotEmpty();
    }

    @Test
    void resultPageHasSidePanelWithClassicPages() throws Exception {
        j.buildAndAssertSuccess(job);
        HtmlPage page = resultHtmlPage("classic", job.getLastBuild());
        assertThat(page.querySelectorAll("#side-panel")).isNotEmpty();
        assertThat(page.querySelectorAll(".app-build-bar")).isEmpty();
        assertThat(page.querySelectorAll(".dependency-check-trend")).isNotEmpty();
        assertThat(page.querySelectorAll("#findings-table")).isNotEmpty();
    }

    private String resultPage(String user, Run<?, ?> build) throws Exception {
        return resultHtmlPage(user, build).asXml();
    }

    private HtmlPage resultHtmlPage(String user, Run<?, ?> build) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false).login(user)) {
            return wc.getPage(build, "dependency-check-findings/");
        }
    }
}
