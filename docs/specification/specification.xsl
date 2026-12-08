<?xml version="1.0" encoding="UTF-8"?>
<!-- Fenix publishing customization; Apache-2.0. Original specification unchanged. -->
<xsl:stylesheet xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:db="http://docbook.org/ns/docbook"
                xmlns:m="http://docbook.org/ns/docbook/modes"
                xmlns="http://www.w3.org/1999/xhtml"
                exclude-result-prefixes="#all" version="3.0">
  <!-- The xslTNG launcher resolves this versioned URI from its Maven JAR. -->
  <xsl:import href="https://cdn.docbook.org/release/xsltng/2.8.5/xslt/docbook.xsl"/>
  <xsl:param name="use-docbook-css" select="'false'"/>
  <xsl:param name="user-css-links" select="'specification.css'"/>
  <xsl:param name="resource-base-uri" select="'./'"/>
  <xsl:param name="fallback-js" select="''"/>
  <xsl:param name="copy-verbatim-js" select="''"/>
  <xsl:param name="verbatim-syntax-highlighter" select="'none'"/>
  <xsl:param name="verbatim-embellishments" select="'false'"/>
  <xsl:param name="verbatim-numbered-elements" select="''"/>
  <xsl:param name="section-toc-depth" select="'2'"/>
  <!-- Do not stamp build time into a preserved historical specification. -->
  <xsl:param name="dc-metadata" select="'false'"/>
  <!-- The historical specification uses DocBook 4 comment blocks as reader notes. -->
  <xsl:template match="db:comment" mode="m:docbook">
    <aside>
      <xsl:apply-templates select="." mode="m:attributes"/>
      <xsl:apply-templates mode="m:docbook"/>
    </aside>
  </xsl:template>
  <xsl:template match="db:book" mode="m:docbook">
    <div class="specification">
      <aside class="fenix-notice">
        <p>Original Ceylon 1.3 language specification by Gavin King and the Ceylon
        contributors, preserved from the Eclipse Ceylon sources. This historical
        specification does not describe every Fenix implementation limitation or
        deliberate platform difference.</p>
        <p><a href="LICENSE">Apache License 2.0</a> · <a href="NOTICE">Source provenance</a></p>
      </aside>
      <xsl:next-match/>
    </div>
  </xsl:template>
</xsl:stylesheet>
