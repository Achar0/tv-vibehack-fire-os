package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

/** Mistakes in the files you edit by hand that would only show on the TV. */
public class ConfigFilesTest {

    private static NodeList elements(String file, String tag) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File("src/main/res/" + file)).getElementsByTagName(tag);
    }

    /** Android refuses plain HTTP to any address that isn't listed: the screensaver would stay on its clock. */
    @Test
    public void theNasPageIsAllowedByTheNetworkRules() throws Exception {
        String url = "";
        NodeList strings = elements("values/config.xml", "string");
        for (int i = 0; i < strings.getLength(); i++) {
            Element e = (Element) strings.item(i);
            if ("nas_page_url".equals(e.getAttribute("name"))) url = e.getTextContent();
        }
        if (!url.startsWith("http://")) return;   // https, or no page
        List<String> allowed = new ArrayList<>();
        NodeList domains = elements("xml/network_security_config.xml", "domain");
        for (int i = 0; i < domains.getLength(); i++) allowed.add(domains.item(i).getTextContent().trim());
        assertTrue(url + " is not in network_security_config.xml " + allowed, allowed.contains(URI.create(url).getHost()));
    }

    /**
     * A weight set on the text itself builds a font for each text, which Android then keeps (25 KB each, every time a
     * tile or a screen is made). Without any weight Outfit draws its thinnest, unreadable from the sofa.
     */
    @Test
    public void textsShareTheFontsOfResFont() throws Exception {
        List<File> files = new ArrayList<>(Arrays.asList(new File("src/main/res/layout").listFiles()));
        files.add(new File("src/main/res/values/styles.xml"));
        for (File f : files) {
            String xml = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            assertFalse(f + ": use @font/outfit_<weight>", xml.contains("fontVariationSettings") || xml.matches("(?s).*@font/outfit[\"<].*"));
        }
    }

    @Test
    public void everyPlaylistHasItsOwnSavedList() {
        assertNotEquals(ChannelsActivity.cacheName("https://example.org/a.m3u8"), ChannelsActivity.cacheName("https://example.org/b.m3u8"));
        assertEquals(ChannelsActivity.cacheName("https://example.org/a.m3u8"), ChannelsActivity.cacheName("https://example.org/a.m3u8"));
        assertTrue(ChannelsActivity.cacheName(null).endsWith(".m3u8"));
    }
}
