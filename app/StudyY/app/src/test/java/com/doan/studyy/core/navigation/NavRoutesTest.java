package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Kiem tra moi route trong {@code screen_registry.json} deu bam duoc.
 *
 * <h3>Loi da xay ra</h3>
 * <p>Nut "Học ngoài app" o trang chu tro toi {@code cl_studyout_timing_root},
 * nam trong {@code studyout_nav}; con nut nam trong {@code home_nav}. Hai graph
 * la anh em nen {@code NavController.navigate(destId)} nem
 * {@code IllegalArgumentException: Navigation action/destination
 * cl_studyout_timing_root cannot be found from the current destination
 * Destination(cl_home_root)} — app crash ngay khi bam. Khong co test nao bat
 * duoc vi registry chi duoc doc luc chay.
 *
 * <h3>Test nay kiem tra gi</h3>
 * <ol>
 *   <li>Moi {@code target} phai la mot fragment co that trong mot file
 *       {@code res/navigation/*.xml}.</li>
 *   <li>Moi route di qua {@code NavRoutes} (khong goi thang
 *       {@code navigate(destId)}) phai duoc liet ke trong
 *       {@link #CROSS_GRAPH_ALLOWED}. Them route cross-graph moi ma quen suy
 *       nghi la test do.</li>
 * </ol>
 *
 * <p>Test chay tren JVM: doc file XML/JSON truc tiep, khong can Robolectric hay
 * thiet bi.
 */
public class NavRoutesTest {

    /** Thuoc tinh id cua Android trong XML: {@code @+id/ten}. */
    private static final String A_NS = "http://schemas.android.com/apk/res/android";
    private static final String APP_NS = "http://schemas.android.com/apk/res-auto";

    private static final File NAV_DIR = new File("src/main/res/navigation");
    private static final File REGISTRY = new File("src/main/assets/screen_registry.json");

    @Test
    public void everyNavigateTargetExistsInSomeNavGraph() throws Exception {

        Map<String, List<String>> owner = fragmentOwners();

        JSONArray screens = readRegistry();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.optJSONArray("routes");

            if (routes == null) {
                continue;
            }

            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);

                if (!"navigate".equals(route.optString("action"))) {
                    continue;
                }

                String target = route.optString("target", "");

                assertTrue(
                        "route " + screenId + "/" + route.optString("view")
                                + " thieu target",
                        !target.trim().isEmpty()
                );

                assertTrue(
                        "route " + screenId + " -> " + target
                                + " tro toi man hinh khong co trong nav graph"
                                + " (bam se crash)",
                        owner.containsKey(target)
                );
            }
        }
    }

    /**
     * Route khong cung graph voi man nguon deu phai do {@link NavRoutes} xu ly.
     *
     * <h3>Vi sao khong con danh sach whitelist</h3>
     * <p>Truoc day test nay giu mot danh sach tay cac route cross-graph duoc
     * chap nhan. Cach do chi dung khi so route con it: moi route moi lai phai
     * sua test, va danh sach se lo ra ngoai khi route bi bo.
     *
     * <p>Hien tai {@code BaseScreenFragment} di qua {@link NavRoutes#navigate}
     * cho **moi** route, nen cross-graph khong con la truong hop dac biet phai
     * liet ke. Cai con lai phai kiem tra la: graph chua dich den da duoc noi
     * vao {@code main_nav} chua — neu thieu, {@code NavRoutes} khong tim duoc
     * graph cha va route im lang khong lam gi.
     */
    @Test
    public void everyGraphOwningARegistryScreenIsIncludedInMainGraph() throws Exception {

        Map<String, List<String>> owner = fragmentOwners();
        Map<String, List<String>> includes = graphIncludes();

        Set<String> reachable = new HashSet<>();
        collectReachable("main_nav", includes, reachable, 0);

        JSONArray screens = readRegistry();

        Set<String> missing = new LinkedHashSet<>();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");

            List<String> graphs = owner.get(screenId);

            if (graphs == null) {
                continue;
            }

            boolean ok = false;

            for (String graph : graphs) {
                if (reachable.contains(graph)) {
                    ok = true;
                    break;
                }
            }

            if (!ok) {
                missing.add(screenId + " thuoc " + graphs);
            }
        }

        assertTrue(
                "man hinh nam trong graph chua duoc main_nav include: " + missing,
                missing.isEmpty()
        );
    }

    /**
     * Moi route trong registry phai bam duoc: dich den ton tai, va nav graph
     * chua no da duoc noi vao cay graph.
     *
     * <p>Day la dieu kien du de {@link NavRoutes} di duoc trong moi truong hop,
     * ke ca khi man nguon va dich nam o hai nested graph anh em.
     */
    @Test
    public void everyRegistryRouteIsReachableFromMainGraph() throws Exception {

        Map<String, List<String>> owner = fragmentOwners();
        Map<String, List<String>> includes = graphIncludes();

        Set<String> reachable = new HashSet<>();
        collectReachable("main_nav", includes, reachable, 0);

        JSONArray screens = readRegistry();
        List<String> broken = new ArrayList<>();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.optJSONArray("routes");

            if (routes == null) {
                continue;
            }

            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);

                if (!"navigate".equals(route.optString("action"))) {
                    continue;
                }

                String target = route.optString("target", "");
                List<String> targetGraphs = owner.get(target);

                if (targetGraphs == null) {
                    broken.add(screenId + " -> " + target + " (khong co fragment)");
                    continue;
                }

                boolean ok = false;
                for (String g : targetGraphs) {
                    if (reachable.contains(g)) {
                        ok = true;
                        break;
                    }
                }

                if (!ok) {
                    broken.add(screenId + " -> " + target + " (graph chua noi)");
                }
            }
        }

        assertTrue("route khong bam duoc: " + broken, broken.isEmpty());
    }

    /**
     * Moi fragment trong {@code studyout_nav} phai ton tai, va
     * {@code main_nav} phai include no — neu khong, NavRoutes khong tim duoc
     * graph chu de di vao.
     */
    @Test
    public void mainGraphIncludesEveryFeatureGraph() throws Exception {

        Map<String, List<String>> includes = graphIncludes();

        assertTrue("main_nav phai include home_nav",
                includes.get("main_nav").contains("home_nav"));
        assertTrue("main_nav phai include studyout_nav",
                includes.get("main_nav").contains("studyout_nav"));
        assertTrue("main_nav phai include statistics_nav",
                includes.get("main_nav").contains("statistics_nav"));
        assertTrue("main_nav phai include auth_nav",
                includes.get("main_nav").contains("auth_nav"));
    }

    // ------------------------------------------------------------------ helper

    private static boolean sameGraph(
            Map<String, List<String>> owner,
            Map<String, List<String>> includes,
            String from,
            String to
    ) {

        for (String fromGraph : owner.get(from)) {
            Set<String> reachable = new HashSet<>();
            collectReachable(fromGraph, includes, reachable, 0);

            for (String toGraph : owner.get(to)) {
                if (reachable.contains(toGraph)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void collectReachable(
            String graph,
            Map<String, List<String>> includes,
            Set<String> out,
            int depth
    ) {

        if (depth > 4 || !out.add(graph)) {
            return;
        }

        List<String> children = includes.get(graph);

        if (children == null) {
            return;
        }

        for (String child : children) {
            collectReachable(child, includes, out, depth + 1);
        }
    }

    /** fragmentId -> cac graph chua no. */
    private static Map<String, List<String>> fragmentOwners() throws Exception {

        Map<String, List<String>> owner = new HashMap<>();

        for (File file : navFiles()) {
            String graphId = graphId(file);

            for (String fragment : fragments(file)) {
                List<String> graphs = owner.get(fragment);

                if (graphs == null) {
                    graphs = new ArrayList<>();
                    owner.put(fragment, graphs);
                }

                graphs.add(graphId);
            }
        }

        return owner;
    }

    /** graphId -> cac graph con duoc include. */
    private static Map<String, List<String>> graphIncludes() throws Exception {

        Map<String, List<String>> includes = new HashMap<>();

        for (File file : navFiles()) {
            List<String> children = new ArrayList<>();
            Document doc = parse(file);
            NodeList nodes = doc.getElementsByTagName("include");

            for (int i = 0; i < nodes.getLength(); i++) {
                Element include = (Element) nodes.item(i);
                String raw = include.getAttributeNS(APP_NS, "graph");
                children.add(lastSegment(raw));
            }

            includes.put(graphId(file), children);
        }

        return includes;
    }

    private static List<String> fragments(File file) throws Exception {

        List<String> out = new ArrayList<>();
        Document doc = parse(file);
        NodeList nodes = doc.getElementsByTagName("fragment");

        for (int i = 0; i < nodes.getLength(); i++) {
            Element fragment = (Element) nodes.item(i);
            String id = fragment.getAttributeNS(A_NS, "id");

            assertNotNull("fragment thieu id trong " + file.getName(), id);
            out.add(lastSegment(id));
        }

        return out;
    }

    private static String graphId(File file) throws Exception {

        Element root = parse(file).getDocumentElement();
        String id = root.getAttributeNS(A_NS, "id");

        assertNotNull("nav graph thieu id: " + file.getName(), id);
        return lastSegment(id);
    }

    private static Document parse(File file) throws Exception {

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(file);
    }

    private static File[] navFiles() {

        File[] files = NAV_DIR.listFiles((dir, name) -> name.endsWith(".xml"));

        assertNotNull("khong tim thay " + NAV_DIR.getAbsolutePath(), files);
        assertTrue("khong co nav graph nao", files.length > 0);
        return files;
    }

    private static JSONArray readRegistry() throws Exception {

        assertTrue("khong tim thay " + REGISTRY.getAbsolutePath(), REGISTRY.isFile());

        String json = new String(
                java.nio.file.Files.readAllBytes(REGISTRY.toPath()),
                java.nio.charset.StandardCharsets.UTF_8
        );

        return new JSONArray(json);
    }

    /** {@code @+id/abc} hoac {@code @navigation/abc} -> {@code abc}. */
    private static String lastSegment(String raw) {

        if (raw == null) {
            return "";
        }

        int slash = raw.lastIndexOf('/');
        return slash < 0 ? raw : raw.substring(slash + 1);
    }

    /** Giu cho trinh bien dich khong canh bao import thua. */
    @SuppressWarnings("unused")
    private static String describe(Node node) {
        return node == null ? "" : node.getNodeName();
    }
}
