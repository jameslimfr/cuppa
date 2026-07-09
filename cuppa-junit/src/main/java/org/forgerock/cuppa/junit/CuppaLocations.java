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

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.junit.runner.Description;

/**
 * Static registry mapping JUnit 4 {@link Description} objects to the source location where their
 * corresponding Cuppa {@code it()} block was declared.
 *
 * <p>Populated by {@link CuppaRunner} when building its {@code Description} tree and read by
 * {@link CuppaNodeNamesHandler} to emit {@code file://} location hints so IntelliJ can navigate to
 * the exact {@code it()} call site on double-click.</p>
 */
final class CuppaLocations {

    private static final ConcurrentMap<Description, ResolvedLocation> LOCATIONS = new ConcurrentHashMap<>();

    private CuppaLocations() {
    }

    static void register(Description description, Class<?> testClass, StackTraceElement location) {
        if (location == null || location.getFileName() == null || location.getLineNumber() <= 0) {
            return;
        }
        String absolutePath = resolveAbsolutePath(testClass, location.getFileName());
        LOCATIONS.put(description, new ResolvedLocation(absolutePath, location.getLineNumber()));
    }

    static ResolvedLocation lookup(Description description) {
        return LOCATIONS.get(description);
    }

    /**
     * Resolves the absolute filesystem path of the source file that {@code testClass} was compiled
     * from. Walks up from the compiled {@code .class} location to a plausible source root, using
     * the test class's package as a hint. Returns {@code null} if the source file cannot be found.
     */
    private static String resolveAbsolutePath(Class<?> testClass, String fileName) {
        try {
            URL classResource = testClass.getResource(testClass.getSimpleName() + ".class");
            if (classResource == null || !"file".equals(classResource.getProtocol())) {
                return null;
            }
            File classFile = new File(classResource.toURI());
            // classFile is like: .../target/test-classes/com/example/LDAPTest.class
            // The compiled-classes directory is `classesRoot` after stripping the package path.
            String packagePath = testClass.getPackage() != null
                    ? testClass.getPackage().getName().replace('.', '/')
                    : "";
            File classesRoot = classFile.getParentFile();
            if (!packagePath.isEmpty()) {
                int segments = packagePath.split("/").length;
                for (int i = 0; i < segments; i++) {
                    classesRoot = classesRoot.getParentFile();
                    if (classesRoot == null) {
                        return null;
                    }
                }
            }
            // classesRoot is now e.g. .../target/test-classes. The source root is a sibling
            // directory: walk up to the module root, then descend into standard Maven layouts.
            File moduleRoot = classesRoot.getParentFile();
            if (moduleRoot != null) {
                moduleRoot = moduleRoot.getParentFile(); // skip 'target'
            }
            if (moduleRoot == null) {
                return null;
            }
            String[] candidateRoots = {"src/test/java", "src/main/java", "src/test/kotlin", "src/main/kotlin"};
            String relativePath = packagePath.isEmpty() ? fileName : packagePath + "/" + fileName;
            for (String root : candidateRoots) {
                File candidate = new File(moduleRoot, root + "/" + relativePath);
                if (candidate.isFile()) {
                    return candidate.getAbsolutePath();
                }
            }
            return null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    static final class ResolvedLocation {
        final String absolutePath;
        final int lineNumber;

        ResolvedLocation(String absolutePath, int lineNumber) {
            this.absolutePath = absolutePath;
            this.lineNumber = lineNumber;
        }
    }
}
