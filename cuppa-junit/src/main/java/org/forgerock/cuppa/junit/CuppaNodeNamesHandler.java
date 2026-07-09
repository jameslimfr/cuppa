/*
 * Copyright 2015-2016 ForgeRock AS.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.forgerock.cuppa.junit;

import com.intellij.junit4.JUnitTestTreeNodeManager;
import org.junit.runner.Description;

/**
 * IntelliJ IDEA {@link JUnitTestTreeNodeManager} that emits {@code file://<path>:<line>} location
 * hints for Cuppa {@code it()} blocks, enabling double-click-to-navigate in the IDE's test runner.
 *
 * <p>Activated by setting the system property {@code nodeNamesHandler} to this class's fully
 * qualified name before {@code com.intellij.junit4.JUnit4TestListener} is loaded. {@link CuppaRunner}
 * does this from a static initializer, so no changes are required in individual test classes.</p>
 *
 * <p>This class only loads if IntelliJ's {@code junit-rt.jar} is on the classpath (which is the
 * case when running under IntelliJ). If it isn't, {@code JUnit4TestListener} silently falls back
 * to the default handler.</p>
 */
public final class CuppaNodeNamesHandler implements JUnitTestTreeNodeManager {

    @Override
    public TestNodePresentation getRootNodePresentation(String fullName) {
        return JAVA_NODE_NAMES_MANAGER.getRootNodePresentation(fullName);
    }

    @Override
    public String getNodeName(String fqName, boolean splitBySlash) {
        return JAVA_NODE_NAMES_MANAGER.getNodeName(fqName, splitBySlash);
    }

    @Override
    public String getTestLocation(Description description, String className, String methodName) {
        CuppaLocations.ResolvedLocation location = CuppaLocations.lookup(description);
        if (location != null && location.absolutePath != null) {
            String url = "file://" + location.absolutePath + ":" + location.lineNumber;
            return "locationHint='" + escape(url) + "'";
        }
        return JAVA_NODE_NAMES_MANAGER.getTestLocation(description, className, methodName);
    }

    /**
     * Minimal TeamCity service-message escaping — quote, apostrophe, newline, pipe, and brackets.
     * Sufficient for file paths and line numbers.
     */
    private static String escape(String value) {
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\n': sb.append("|n"); break;
                case '\r': sb.append("|r"); break;
                case '\'': sb.append("|'"); break;
                case '|':  sb.append("||"); break;
                case '[':  sb.append("|["); break;
                case ']':  sb.append("|]"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }
}
