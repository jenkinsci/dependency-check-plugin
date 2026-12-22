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
 * The Dependency-Check page of a build. With the new build page, the page is a tab of the build: it has the bar of the
 * build instead of the side panel.
 */
@WithJenkins
class ResultPageTest {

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
        report.copyFrom(ResultPageTest.class.getResourceAsStream("parser/dependency-check-report.xml"));
        job.setDefinition(new CpsFlowDefinition("node { dependencyCheckPublisher() }", true));
        j.buildAndAssertSuccess(job);
        j.buildAndAssertSuccess(job);
    }

    @Test
    void resultPageIsTabOfBuildWithNewBuildPage() throws Exception {
        HtmlPage page = resultPage("alice", job.getLastBuild());
        assertThat(page.querySelectorAll(".app-build-bar")).isNotEmpty();
        assertThat(page.querySelectorAll("#side-panel")).isEmpty();
        assertThat(page.querySelectorAll("#findings-table")).isNotEmpty();
        assertThat(page.asXml()).doesNotContain("echarts-trend");
    }

    @Test
    void resultPageHasSidePanelWithClassicPages() throws Exception {
        HtmlPage page = resultPage("classic", job.getLastBuild());
        assertThat(page.querySelectorAll("#side-panel")).isNotEmpty();
        assertThat(page.querySelectorAll(".app-build-bar")).isEmpty();
        assertThat(page.querySelectorAll("#findings-table")).isNotEmpty();
        assertThat(page.asXml()).doesNotContain("echarts-trend");
    }

    private HtmlPage resultPage(String user, Run<?, ?> build) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false).login(user)) {
            return wc.getPage(build, "dependency-check-findings/");
        }
    }
}
