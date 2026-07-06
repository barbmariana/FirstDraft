package org.example.persistence;

import org.example.model.ElementType;
import org.example.model.ScreenplayElement;
import org.example.model.ScreenplayProject;
import org.w3c.dom.*;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes Final Draft .fdx XML format. */
public class FdxSerializer {

    public ScreenplayProject load(File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // Disable external entity processing for security
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.parse(file);
        doc.getDocumentElement().normalize();

        ScreenplayProject project = new ScreenplayProject();
        project.setTitle(file.getName().replace(".fdx", ""));
        project.setAuthor("");
        project.setScriptType("Feature Film");

        // Extract title from TitlePage if present
        NodeList titleNodes = doc.getElementsByTagName("TitlePage");
        if (titleNodes.getLength() > 0) {
            Node titlePage = titleNodes.item(0);
            NodeList paras = ((Element) titlePage).getElementsByTagName("Paragraph");
            for (int i = 0; i < paras.getLength(); i++) {
                Element para = (Element) paras.item(i);
                String paraType = para.getAttribute("Type");
                if ("Title".equalsIgnoreCase(paraType)) {
                    project.setTitle(getTextContent(para));
                } else if ("Author".equalsIgnoreCase(paraType)) {
                    project.setAuthor(getTextContent(para));
                }
            }
        }

        // Extract screenplay content
        List<ScreenplayElement> elements = new ArrayList<>();
        NodeList contentNodes = doc.getElementsByTagName("Content");
        for (int c = 0; c < contentNodes.getLength(); c++) {
            Node contentNode = contentNodes.item(c);
            // Skip TitlePage content
            if (contentNode.getParentNode() != null &&
                "TitlePage".equals(contentNode.getParentNode().getNodeName())) {
                continue;
            }
            NodeList paras = contentNode.getChildNodes();
            for (int i = 0; i < paras.getLength(); i++) {
                Node node = paras.item(i);
                if (!"Paragraph".equals(node.getNodeName())) continue;
                Element para = (Element) node;
                String fdxType = para.getAttribute("Type");
                String text = getTextContent(para);
                if (!text.trim().isEmpty()) {
                    elements.add(new ScreenplayElement(ElementType.fromFdxType(fdxType), text));
                }
            }
        }

        project.setElements(elements);
        return project;
    }

    public void save(ScreenplayProject project, File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document doc = builder.newDocument();

        Element root = doc.createElement("FinalDraft");
        root.setAttribute("DocumentType", "Script");
        root.setAttribute("Template", "No");
        root.setAttribute("Version", "1");
        doc.appendChild(root);

        // Title page
        Element titlePage = doc.createElement("TitlePage");
        Element titleContent = doc.createElement("Content");
        addParagraph(doc, titleContent, "Title", project.getTitle());
        if (!project.getAuthor().isEmpty()) {
            addParagraph(doc, titleContent, "Author", project.getAuthor());
        }
        titlePage.appendChild(titleContent);
        root.appendChild(titlePage);

        // Script content
        Element content = doc.createElement("Content");
        for (ScreenplayElement el : project.getElements()) {
            addParagraph(doc, content, el.getType().fdxType(), el.getText());
        }
        root.appendChild(content);

        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer transformer = tf.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.STANDALONE, "yes");
        transformer.transform(new DOMSource(doc), new StreamResult(file));
    }

    private void addParagraph(Document doc, Element parent, String type, String text) {
        Element para = doc.createElement("Paragraph");
        para.setAttribute("Type", type);
        Element textEl = doc.createElement("Text");
        textEl.setTextContent(text);
        para.appendChild(textEl);
        parent.appendChild(para);
    }

    private String getTextContent(Element para) {
        NodeList texts = para.getElementsByTagName("Text");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texts.getLength(); i++) {
            sb.append(texts.item(i).getTextContent());
        }
        return sb.toString().trim();
    }
}
