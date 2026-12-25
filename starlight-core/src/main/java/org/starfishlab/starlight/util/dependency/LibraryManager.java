package org.starfishlab.starlight.util.dependency;

import me.gb2022.commons.container.OrderedHashMap;
import me.gb2022.commons.http.HttpMethod;
import me.gb2022.commons.http.HttpRequest;
import org.apache.logging.log4j.Logger;
import org.starfishlab.starlight.SLPluginEnvironment;
import org.starfishlab.starlight.StarlightCore;
import org.starfishlab.starlight.framework.SLPluginHandle;
import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import sun.misc.Unsafe;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.jar.JarFile;

public final class LibraryManager {
    public static final Logger LOGGER = StarlightCore.createLogger("LibraryManager");

    private final String repositoryURL;
    private final String workingDirectory;
    private final OrderedHashMap<String, URL> loadedURLs = new OrderedHashMap<>();
    private final Set<String> loggedURLs = new HashSet<>();
    private final Set<String> loadFailedClasses = new HashSet<>();
    private final boolean loadFully;

    public LibraryManager(String repositoryURL, String workingDirectory, boolean loadFully) {
        this.repositoryURL = repositoryURL.replace("https://", "").replace("http://", "");
        this.workingDirectory = workingDirectory;
        this.loadFully = loadFully;
    }

    public static void prepareEnvironment(LibraryManager lm, SLPluginHandle p) {
        lm.resolveDependencies(p.getMetadata().getDependencies());
        lm.injectLibraries(p);
        if (lm.loadFully) {
            lm.loadFullJar(p.classLoader(), p.getFile(), true);
        }
    }

    public static void loadClass(String className, ClassLoader loader, Set<String> set) throws Exception {
        var n = className.replace("/", ".").replaceAll("\\.class$", "");

        if (set.contains(n)) {
            return;
        }

        try {
            loader.loadClass(className);
            set.add(n);
        } catch (NoClassDefFoundError e) {
            loadClass(e.getMessage(), loader, set);
            loadClass(n, loader, set);
        }
    }

    public void loadFullJar(@NotNull ClassLoader loader, File jar, boolean log) {
        var classes = new HashSet<String>();

        try (JarFile jarFile = new JarFile(jar)) {
            var entries = jarFile.entries();

            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }

                var className = entry.getName().replace("/", ".").replaceAll("\\.class$", "");

                if (this.loadFailedClasses.contains(className)) {
                    continue;
                }

                try {
                    loadClass(className, loader, classes);
                } catch (ClassNotFoundException e) {
                    this.loadFailedClasses.add(className);
                    if (SLPluginEnvironment.isDebug()) {
                        LOGGER.info("Failed to load class with dep missing: {}({})", className, e.getMessage());
                    }
                } catch (Throwable e) {
                    this.loadFailedClasses.add(className);
                    if (e.getClass() == UnsupportedClassVersionError.class) {
                        // LOGGER.info("Failed to load class {} of unsupported version.", className);
                        continue;
                    }

                    LOGGER.warn("failed to load class {}: {}({})", className, e.getClass().getName(), e.getMessage());
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        if (log) {
            LOGGER.info("Loaded library {} ({} classes).", jar.getName(), classes.size());
        }
    }

    public InputStream getPOMDocumentIS(GradleDependency dependency) throws Exception {
        var pf = new File(this.workingDirectory + "/maven-poms/" + dependency.toFlatPomPath());

        if (!pf.exists() || pf.length() == 0) {
            String pomUrl = this.repositoryURL + dependency.toPomPath();
            if (pf.getParentFile().mkdirs()) {
                LOGGER.info("created pom dir {}", pf.getParentFile().getAbsolutePath());
            }
            if (!pf.createNewFile()) {
                LOGGER.error("failed to create pom file {}", pf.getAbsolutePath());
            }

            var conn = HttpRequest.https(HttpMethod.GET, pomUrl).build().createConnection();
            try {
                var code = conn.getResponseCode();

                if (code != 200) {
                    throw new IOException("Failed to download POM: " + pomUrl + ", status: " + conn.getContent());
                }

                try (var in = conn.getInputStream(); var out = new FileOutputStream(pf)) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }

                    conn.disconnect();
                }
            } catch (Exception e) {
                conn.disconnect();
                throw e;
            }
        }

        return new FileInputStream(pf);
    }

    public File getDependencyFile(GradleDependency dependency) throws Exception {
        var pointer = new File(this.workingDirectory + "/maven-libraries/" + dependency.toFlatFilePath());

        if (pointer.exists() && pointer.length() > 0) {
            return pointer;
        }

        if (pointer.getParentFile().mkdirs()) {
            LOGGER.info("created jar dir {}", pointer.getParentFile().getAbsolutePath());
        }
        if (!pointer.createNewFile()) {
            LOGGER.error("failed to create jar file {}", pointer.getAbsolutePath());
        }

        var url = this.repositoryURL + dependency.toMavenPath();
        var conn = HttpRequest.https(HttpMethod.GET, url).build().createConnection();

        try {
            var code = conn.getResponseCode();

            if (code != 200) {
                throw new IOException("Failed to download: " + url + ", status: " + conn.getResponseMessage());
            }

            try (var in = conn.getInputStream(); var out = new FileOutputStream(pointer)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            LOGGER.info("Downloaded {} -> {} ({}KB)", dependency.toString(), url, pointer.length() / 1024);
            conn.disconnect();

            return pointer;
        } catch (Exception e) {
            LOGGER.catching(e);
            conn.disconnect();
            throw e;
        }
    }

    public void resolveDependencies(Collection<GradleDependency> dependencies) {
        var v = new ArrayList<String>();

        for (var dep : dependencies) {
            try {
                checkDependencyFully(dep, v);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public List<GradleDependency> resolvePOMDependencies(GradleDependency dependency) throws Exception {
        return parseDependencies(dependency, getPOMDocumentIS(dependency));
    }

    public void clearCache() {
        delete(Paths.get(this.workingDirectory + "/maven-poms"));
        delete(Paths.get(this.workingDirectory + "/maven-libraries"));
    }

    public Map<String, URL> getLoadedURLs() {
        return loadedURLs;
    }


    public boolean addURL(URLClassLoader cl, URL url) {
        for (var u : cl.getURLs()) {
            if (u.toString().equals(url.toString())) {
                return false;
            }
        }

        try {
            var addURLMethod = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
            try {
                addURLMethod.setAccessible(true);
            } catch (Exception e) {
                var c_unsafe = Class.forName("sun.misc.Unsafe");
                var f_unsafe = c_unsafe.getDeclaredField("theUnsafe");

                f_unsafe.setAccessible(true);

                var unsafe = (Unsafe) f_unsafe.get(null);
                var baseModule = Object.class.getModule();
                var c_current = LibraryManager.class; //suggest: use ref if error
                var addr = unsafe.objectFieldOffset(Class.class.getDeclaredField("module"));
                var prev = unsafe.getAndSetObject(c_current, addr, baseModule);

                addURLMethod.setAccessible(true);
                unsafe.getAndSetObject(c_current, addr, prev);
            }
            addURLMethod.invoke(cl, url);


            var f = new File(url.toURI());
            var log = !this.loggedURLs.contains(url.toString());

            if (this.loadFully) {
                loadFullJar(cl, f, log);
            } else {
                if (log) {
                    LOGGER.info("Loaded library(URL): {}({}KiB)", f.getName(), f.length() / 1024);
                }
            }

            this.loggedURLs.add(url.toString());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return true;
    }

    public void injectLibraries(Object context) {
        var cl = (URLClassLoader) context.getClass().getClassLoader();
        var counter = 0;
        for (var url : this.loadedURLs.values()) {
            if (this.addURL(cl, url)) {
                counter++;
            }
        }

        LOGGER.info("Loaded {} extra libs.", counter);
    }


    private void checkDependencyFully(GradleDependency dependency, List<String> visited) throws Exception {
        var dependencyKey = dependency.toString();

        var file = getDependencyFile(dependency);

        try {
            var parents = resolvePOMDependencies(dependency);
            for (var parent : parents) {
                //checkDependencyFully(parent, visited);
            }
        } catch (Exception e) {
            LOGGER.catching(e);
            e.printStackTrace();
        }

        if (!visited.contains(dependencyKey)) {
            this.loadedURLs.put(dependencyKey, file.toURI().toURL());
            visited.add(dependencyKey);
        }
    }


    public List<GradleDependency> parseDependencies(GradleDependency owner, InputStream stream) throws Exception {
        var dependencies = new ArrayList<GradleDependency>();

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();

        Document document = builder.parse(stream);
        document.getDocumentElement().normalize();

        // 获取所有dependency节点
        NodeList dependencyNodes = document.getElementsByTagName("dependency");

        for (int i = 0; i < dependencyNodes.getLength(); i++) {
            var dependencyNode = dependencyNodes.item(i);

            if (dependencyNode.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }

            var dependencyElement = (Element) dependencyNode;

            // 提取dependency信息
            var groupId = dependencyElement.getElementsByTagName("groupId").item(0).getTextContent().trim();
            var artifactId = dependencyElement.getElementsByTagName("artifactId").item(0).getTextContent().trim();

            var l_ver = dependencyElement.getElementsByTagName("version");
            var version = l_ver.getLength() == 0 ? owner.getVersion() : l_ver.item(0).getTextContent().trim();

            var l_optional = dependencyElement.getElementsByTagName("optional");
            var optional = l_optional.getLength() != 0 && Boolean.parseBoolean(l_optional.item(0)
                                                                                         .getTextContent()
                                                                                         .trim());

            if (optional) {
                continue;
            }

            var dep = new GradleDependency(groupId, artifactId, version);

            dependencies.add(dep);
        }

        return dependencies;
    }

    private GradleDependency dispatchPOMDependencies(String[] lines, int startIndex) {
        var groupId = "";
        var artifactId = "";
        var version = "";
        var scope = "compile";

        for (int i = startIndex; i < lines.length; i++) {
            var line = lines[i].trim();

            if (line.contains("</dependency>")) {
                break;
            }

            if (line.contains("<groupId>")) {
                groupId = extractXmlValue(line, "groupId");
            } else if (line.contains("<artifactId>")) {
                artifactId = extractXmlValue(line, "artifactId");
            } else if (line.contains("<version>")) {
                version = extractXmlValue(line, "version");
            } else if (line.contains("<scope>")) {
                scope = extractXmlValue(line, "scope");
            }
        }

        // 只处理compile和runtime范围的依赖
        if ("compile".equals(scope) || "runtime".equals(scope) || scope.isEmpty()) {
            return new GradleDependency(groupId, artifactId, version);
        }

        return null;
    }

    private String extractXmlValue(String line, String tagName) {
        int start = line.indexOf("<" + tagName + ">") + tagName.length() + 2;
        int end = line.indexOf("</" + tagName + ">");
        if (start > 0 && end > start) {
            return line.substring(start, end).trim();
        }
        return "";
    }

    private void delete(Path libPath) {
        if (!Files.exists(libPath)) {
            return;
        }

        try (var s = Files.walk(libPath)) {
            s.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException e) {
                    System.err.println("Failed to delete: " + path);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}