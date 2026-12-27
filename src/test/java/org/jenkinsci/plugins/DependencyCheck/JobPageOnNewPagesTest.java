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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import hudson.FilePath;
import hudson.model.User;
import java.util.Map;
import jenkins.model.experimentalflags.UserExperimentalFlagsProperty;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/*
 * The trend and the latest result on the job page. The new job page leaves out the latest result, which the build
 * shows. With the new job page and the new build page, the job page has no trend either.
 */
@WithJenkins
class JobPageOnNewPagesTest {

    private static final String TREND = "Dependency-Check Trend";

    private static final String LATEST = "Latest Dependency-Check";

    private JenkinsRule j;

    private WorkflowJob job;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        User.getById("classic", true);
        User.getById("newjob", true)
                .addProperty(new UserExperimentalFlagsProperty(Map.of("new-job-page.flag", "true")));
        User.getById("alice", true)
                .addProperty(new UserExperimentalFlagsProperty(
                        Map.of("new-job-page.flag", "true", "new-build-page.flag", "true")));

        job = j.jenkins.createProject(WorkflowJob.class, "p");
        FilePath report = j.jenkins.getWorkspaceFor(job).child("dependency-check-report.xml");
        report.copyFrom(JobPageOnNewPagesTest.class.getResourceAsStream("parser/dependency-check-report.xml"));
        job.setDefinition(new CpsFlowDefinition("node { dependencyCheckPublisher() }", true));
        j.buildAndAssertSuccess(job);
        j.buildAndAssertSuccess(job);
    }

    @Test
    void newJobAndBuildPagesHaveNoTrendAndNoLatestResult() throws Exception {
        assumeTrue(hasNewJobPage(), "Jenkins has the new job page");
        assertThat(jobPage("alice")).doesNotContain(TREND).doesNotContain(LATEST);
    }

    @Test
    void newJobPageWithClassicBuildPageShowsTrendButNoLatestResult() throws Exception {
        assumeTrue(hasNewJobPage(), "Jenkins has the new job page");
        assertThat(jobPage("newjob")).contains(TREND).doesNotContain(LATEST);
    }

    @Test
    void classicJobPageShowsTrendAndLatestResult() throws Exception {
        assertThat(jobPage("classic")).contains(TREND).contains(LATEST);
    }

    /**
     * Whether Jenkins has the new job page, i.e. is 2.533 or newer.
     */
    private static boolean hasNewJobPage() {
        try {
            Class.forName("jenkins.model.experimentalflags.NewJobPageUserExperimentalFlag");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private String jobPage(String user) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false).login(user)) {
            return wc.getPage(job).asXml();
        }
    }
}
