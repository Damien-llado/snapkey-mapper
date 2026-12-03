package io.github.damienllado.snapkeymapper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Pattern;

public class ShareTest {
    @Test
    public void anAddLinkCarriesARecipeIdOnly() {
        assertEquals("spotify-open-playlist", Share.linkRecipe("snapkeymapper://add?v=1&r=spotify-open-playlist"));
        assertEquals("actions-torch", Share.linkRecipe("snapkeymapper://add?v=1&r=actions-torch"));
    }

    @Test
    public void aNewerVersionIsToldApart() {
        assertEquals("", Share.linkRecipe("snapkeymapper://add?v=2&r=actions-torch"));
    }

    @Test
    public void anythingElseIsRefused() {
        for (String bad : new String[]{null, "", "snapkeymapper://add", "snapkeymapper://add?r=actions-torch", "snapkeymapper://add?v=1&r=", "snapkeymapper://add?v=1&r=Actions-Torch",
                "snapkeymapper://add?v=1&r=actions-torch&l=tel:112", "snapkeymapper://add?v=1&r=a%20b", "snapkeymapper://add?v=1&r=../x", "snapkeymapper://add?v=1&r=actions-torch#Intent;component=a/b;end",
                "snapkeymapper://other?v=1&r=actions-torch", "snapkey://add?v=1&r=actions-torch", "https://remapsnapkey.com/add/?r=actions-torch", "snapkeymapper://add?v=1&r=actions-torch\nSKM1 l:tel:112"}) {
            assertNull(String.valueOf(bad), Share.linkRecipe(bad));
        }
    }

    /** The website builds its links from the recipe ids, and the built-in actions of the library must be ones this version runs. */
    @Test
    public void everyLibraryRecipeCanBeLinkedAndRun() throws Exception {
        String recipes = new String(Files.readAllBytes(Paths.get("src/main/assets/recipes/recipes.json")), StandardCharsets.UTF_8);
        java.util.regex.Matcher id = Pattern.compile("\\{\\s*\"id\": \"([^\"]+)\",\\s*\"title\"").matcher(recipes);
        int n = 0;
        for (; id.find(); n++) assertEquals(id.group(1), id.group(1), Share.linkRecipe("snapkeymapper://add?v=1&r=" + id.group(1)));
        assertTrue(n > 100);
        java.util.regex.Matcher link = Pattern.compile("\"link\": \"(snapkey:[^\"]+)\"").matcher(recipes);
        while (link.find()) assertTrue(link.group(1), Actions.known(link.group(1).replaceAll("\\[[A-Z_]+]", "60")));
    }

    /** An "Add to my key" link can only name a library recipe: none of them may call, send, or aim at one component on its own. */
    @Test
    public void noLibraryRecipeActsWithoutTheUser() throws Exception {
        String recipes = new String(Files.readAllBytes(Paths.get("src/main/assets/recipes/recipes.json")), StandardCharsets.UTF_8);
        assertFalse(Pattern.compile("action=android\\.intent\\.action\\.(CALL|SEND|SEND_MULTIPLE|DELETE)\\b|component=").matcher(recipes).find());
    }
}
