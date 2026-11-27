package com.servet.mobile.tests;

import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

/**
 * mvn test için giriş noktası: features/ altındaki her .feature koşar. Bu modülün cihazsız birim testleri
 * -Dgroups=unit ile seçilince hiçbir senaryo kalmaz; bu yüzden boş suit başarısız sayılmaz.
 */
@Suite(failIfNoTests = false)
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
class RunCucumberTest {
}
