package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import com.doan.studyy.core.navigation.ScreenRegistry;

public class ScreenRegistryTest {
    @Test
    public void resourceNamesSanitizeEveryNonAlphanumericCharacter() {
        assertEquals("node_I422_531_44_2", ScreenRegistry.resourceName("node_", "I422:531;44/2"));
        assertEquals("screen_422_511", ScreenRegistry.resourceName("screen_", "422:511"));
    }

    @Test
    public void registryAndRoutesDefensivelyCopyInputs() {
        List<ScreenRegistry.Route> routes = new ArrayList<>();
        routes.add(new ScreenRegistry.Route("node_422_531", "422:2507", "navigate", "Login"));
        ScreenRegistry.Spec login = spec("422:511", 1, routes);
        List<ScreenRegistry.Spec> specs = new ArrayList<>(Arrays.asList(login, spec("422:2507", 12, Collections.emptyList())));
        ScreenRegistry registry = new ScreenRegistry(specs);
        routes.clear();
        specs.clear();
        assertEquals(2, registry.all().size());
        assertEquals(1, registry.require("422:511").routes.size());
        assertThrows(UnsupportedOperationException.class, () -> registry.all().clear());
        assertThrows(UnsupportedOperationException.class, () -> login.routes.clear());
    }

    @Test
    public void duplicateScreensAndUnknownNavigationTargetsAreRejected() {
        ScreenRegistry.Spec login = spec("422:511", 1, Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> new ScreenRegistry(Arrays.asList(login, login)));
        ScreenRegistry.Spec broken = spec("422:511", 1, Collections.singletonList(
                new ScreenRegistry.Route("node_422_531", "missing", "navigate", "Login")));
        assertThrows(IllegalArgumentException.class, () -> new ScreenRegistry(Collections.singletonList(broken)));
    }

    @Test
    public void componentToggleTargetsDoNotNeedToBeScreens() {
        ScreenRegistry.Spec login = spec("422:511", 1, Collections.singletonList(
                new ScreenRegistry.Route("node_422_531", "422:5674", "toggle", "Eye")));
        assertEquals(1, new ScreenRegistry(Collections.singletonList(login)).all().size());
    }

    @Test
    public void profileIsOutsideAuthenticationStack() {
        assertTrue(ScreenRegistry.isAuthenticationScreen("422:535"));
        assertTrue(ScreenRegistry.isAuthenticationScreen("422:3519"));
        assertFalse(ScreenRegistry.isAuthenticationScreen("422:622"));
        assertFalse(ScreenRegistry.isAuthenticationScreen("422:4150"));
        assertTrue(ScreenRegistry.isBottomNavigationRoot("422:774"));
        assertFalse(ScreenRegistry.isBottomNavigationRoot("422:840"));
    }

    @Test
    public void invalidModulesKindsAndResourcePathsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> spec("422:511", 14, Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> new ScreenRegistry.Spec("422:511", "Login", 1,
                "../layout", "#f6f8fd", "page", Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> new ScreenRegistry.Spec("422:511", "Login", 1,
                "screen_422_511", "#f6f8fd", "unknown", Collections.emptyList()));
    }

    private ScreenRegistry.Spec spec(String id, int module, List<ScreenRegistry.Route> routes) {
        return new ScreenRegistry.Spec(id, id, module, ScreenRegistry.resourceName("screen_", id),
                "#f6f8fd", "page", routes);
    }
}
