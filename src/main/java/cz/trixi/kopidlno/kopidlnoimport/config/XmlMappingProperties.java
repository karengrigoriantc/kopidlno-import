package cz.trixi.kopidlno.kopidlnoimport.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Externalizes XML tag definitions to {@code application.properties}.
 * <p>
 * Decouples parsing logic from specific XML tag names, allowing the application
 * to adapt to schema changes (e.g., language changes) without recompilation.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.xml-mapping")
public class XmlMappingProperties {

    private TagMapping municipality = new TagMapping();
    private PartTagMapping municipalityPart = new PartTagMapping();

    /**
     * Defines XML element names for a standard entity.
     */
    @Data
    public static class TagMapping {
        private String root;
        private String code;
        private String name;
    }

    /**
     * Extended mapping including a foreign key reference tag.
     */
    @Data
    public static class PartTagMapping extends TagMapping {
        private String parentCode;
    }
}