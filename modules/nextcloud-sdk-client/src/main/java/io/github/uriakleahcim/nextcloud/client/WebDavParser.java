package io.github.uriakleahcim.nextcloud.client;

import java.io.ByteArrayInputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

final class WebDavParser {
    List<WebDavResource> resources(byte[] xml) {
        Document document = document(xml);
        NodeList responseNodes = document.getElementsByTagNameNS("*", "response");
        List<WebDavResource> resources = new ArrayList<>();
        for (int index = 0; index < responseNodes.getLength(); index++) {
            Node node = responseNodes.item(index);
            if (node instanceof Element response) {
                resources.add(resource(response));
            }
        }
        return List.copyOf(resources);
    }

    List<TrashItem> trashItems(byte[] xml) {
        Document document = document(xml);
        NodeList responseNodes = document.getElementsByTagNameNS("*", "response");
        List<TrashItem> items = new ArrayList<>();
        for (int index = 0; index < responseNodes.getLength(); index++) {
            Node node = responseNodes.item(index);
            if (node instanceof Element response) {
                items.add(trashItem(response));
            }
        }
        return List.copyOf(items);
    }

    List<FileVersion> fileVersions(byte[] xml) {
        Document document = document(xml);
        NodeList responseNodes = document.getElementsByTagNameNS("*", "response");
        List<FileVersion> items = new ArrayList<>();
        for (int index = 0; index < responseNodes.getLength(); index++) {
            Node node = responseNodes.item(index);
            if (node instanceof Element response) {
                FileVersion version = fileVersion(response);
                if (version != null) {
                    items.add(version);
                }
            }
        }
        return List.copyOf(items);
    }

    List<CommentInfo> comments(byte[] xml) {
        Document document = document(xml);
        NodeList responseNodes = document.getElementsByTagNameNS("*", "response");
        List<CommentInfo> items = new ArrayList<>();
        for (int index = 0; index < responseNodes.getLength(); index++) {
            Node node = responseNodes.item(index);
            if (node instanceof Element response) {
                CommentInfo comment = comment(response);
                if (comment != null) {
                    items.add(comment);
                }
            }
        }
        return List.copyOf(items);
    }

    private CommentInfo comment(Element response) {
        String href = firstText(response, "href");
        Element prop = firstElement(response, "prop");
        if (prop == null) {
            return null;
        }
        boolean collection = firstElement(prop, "collection") != null;
        String id = firstText(prop, "id");
        if (id == null) {
            id = nameFromHref(href);
        }
        String message = firstText(prop, "message");
        if (collection && message == null && (id == null || id.matches("^\\D.*"))) {
            return null;
        }
        String parentId = firstText(prop, "parentId");
        if (parentId == null) {
            parentId = firstText(prop, "parent-id");
        }
        String topmostParentId = firstText(prop, "topmostParentId");
        if (topmostParentId == null) {
            topmostParentId = firstText(prop, "topmost-parent-id");
        }
        Integer childrenCount = intValue(firstText(prop, "childrenCount"));
        if (childrenCount == null) {
            childrenCount = intValue(firstText(prop, "children-count"));
        }
        String verb = firstText(prop, "verb");
        String actorType = firstText(prop, "actorType");
        if (actorType == null) {
            actorType = firstText(prop, "actor-type");
        }
        String actorId = firstText(prop, "actorId");
        if (actorId == null) {
            actorId = firstText(prop, "actor-id");
        }
        String actorDisplayName = firstText(prop, "actorDisplayName");
        if (actorDisplayName == null) {
            actorDisplayName = firstText(prop, "actor-display-name");
        }
        String creationDateTime = firstText(prop, "creationDateTime");
        if (creationDateTime == null) {
            creationDateTime = firstText(prop, "creation-date-time");
        }
        String latestChildDateTime = firstText(prop, "latestChildDateTime");
        if (latestChildDateTime == null) {
            latestChildDateTime = firstText(prop, "latest-child-date-time");
        }
        String unreadText = firstText(prop, "isUnread");
        if (unreadText == null) {
            unreadText = firstText(prop, "is-unread");
        }
        Boolean isUnread = unreadText == null ? null : Boolean.parseBoolean(unreadText) || "1".equals(unreadText);

        return new CommentInfo(
                id,
                parentId,
                topmostParentId,
                childrenCount,
                message,
                verb,
                actorType,
                actorId,
                actorDisplayName,
                creationDateTime,
                latestChildDateTime,
                isUnread,
                href
        );
    }

    private FileVersion fileVersion(Element response) {
        String href = firstText(response, "href");
        if (href == null || href.isBlank()) {
            return null;
        }
        Element prop = firstElement(response, "prop");
        boolean collection = prop != null && firstElement(prop, "collection") != null;
        Long size = longValue(firstText(prop, "getcontentlength"));
        String name = nameFromHref(href);

        String[] parts = href.split("/");
        List<String> validParts = new ArrayList<>();
        for (String p : parts) {
            if (!p.isBlank()) {
                validParts.add(p);
            }
        }
        int versionsIdx = -1;
        for (int i = 0; i < validParts.size(); i++) {
            if ("versions".equalsIgnoreCase(validParts.get(i))) {
                versionsIdx = i;
            }
        }
        String fileId = null;
        String versionId = null;
        if (versionsIdx >= 0 && validParts.size() > versionsIdx + 1) {
            fileId = validParts.get(versionsIdx + 1);
            if (validParts.size() > versionsIdx + 2) {
                versionId = validParts.get(versionsIdx + 2);
            }
        }
        if (versionId == null) {
            if (collection) {
                return null;
            }
            versionId = name;
        }
        Long timestamp = null;
        try {
            if (versionId.matches("^\\d+$")) {
                timestamp = Long.parseLong(versionId);
            }
        } catch (Exception ignored) {
        }
        return new FileVersion(
                href,
                fileId,
                versionId,
                collection,
                size,
                firstText(prop, "getcontenttype"),
                firstText(prop, "getetag"),
                firstText(prop, "getlastmodified"),
                timestamp);
    }

    private TrashItem trashItem(Element response) {
        String href = firstText(response, "href");
        Element prop = firstElement(response, "prop");
        boolean collection = prop != null && firstElement(prop, "collection") != null;
        Long size = longValue(firstText(prop, "getcontentlength"));
        String trashId = nameFromHref(href);
        String originalLocation = firstText(prop, "trashbin-original-location");
        String originalName = firstText(prop, "trashbin-filename");
        if (originalName == null || originalName.isBlank()) {
            originalName = trashId;
        }
        Long deletionTime = longValue(firstText(prop, "trashbin-deletion-time"));
        return new TrashItem(
                href,
                trashId,
                originalLocation,
                originalName,
                collection,
                size,
                firstText(prop, "getcontenttype"),
                firstText(prop, "getetag"),
                firstText(prop, "getlastmodified"),
                deletionTime);
    }

    private WebDavResource resource(Element response) {
        String href = firstText(response, "href");
        Element prop = firstElement(response, "prop");
        boolean collection = prop != null && firstElement(prop, "collection") != null;
        Long size = longValue(firstText(prop, "getcontentlength"));
        Integer favorite = intValue(firstText(prop, "favorite"));
        return new WebDavResource(
                href,
                nameFromHref(href),
                collection,
                size,
                firstText(prop, "getcontenttype"),
                firstText(prop, "getetag"),
                firstText(prop, "getlastmodified"),
                favorite,
                firstText(prop, "permissions"),
                firstText(prop, "owner-id"),
                firstText(prop, "owner-display-name"));
    }

    private Document document(byte[] xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            disableExternalEntities(factory);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml == null ? new byte[0] : xml));
        } catch (Exception ex) {
            throw new NextcloudClientException("invalid_webdav_xml", "Invalid WebDAV multistatus XML", ex);
        }
    }

    private static void disableExternalEntities(DocumentBuilderFactory factory) throws ParserConfigurationException {
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
    }

    private static Element firstElement(Element element, String localName) {
        if (element == null) {
            return null;
        }
        NodeList nodes = element.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() == 0) {
            return null;
        }
        Node first = nodes.item(0);
        return first instanceof Element value ? value : null;
    }

    private static String firstText(Element element, String localName) {
        Element value = firstElement(element, localName);
        if (value == null) {
            return null;
        }
        String text = value.getTextContent();
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static Long longValue(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer intValue(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String nameFromHref(String href) {
        if (href == null || href.isBlank()) {
            return null;
        }
        String trimmed = href.endsWith("/") ? href.substring(0, href.length() - 1) : href;
        int lastSlash = trimmed.lastIndexOf('/');
        String name = lastSlash >= 0 ? trimmed.substring(lastSlash + 1) : trimmed;
        return URLDecoder.decode(name, StandardCharsets.UTF_8);
    }
}
