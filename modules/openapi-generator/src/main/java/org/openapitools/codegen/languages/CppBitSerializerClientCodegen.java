package org.openapitools.codegen.languages;

import org.openapitools.codegen.*;
import org.openapitools.codegen.meta.features.DataTypeFeature;
import org.openapitools.codegen.meta.features.DocumentationFeature;
import org.openapitools.codegen.meta.features.SecurityFeature;

import java.io.File;
import java.util.EnumSet;

/**
 * Client generator for BitSerializer-based C++ code.
 *
 * <p>Model generation and the nullable/optional field policy are inherited from
 * {@link CppBitSerializerModelCodegen}; this class adds the API templates and
 * the top-level output layout.</p>
 */
public class CppBitSerializerClientCodegen extends CppBitSerializerModelCodegen {
    public static final String DEFAULT_PACKAGE_NAME = "CppBitSerializerOpenAPIClient";

    protected String packageName = DEFAULT_PACKAGE_NAME;

    public CodegenType getTag() {
        return CodegenType.CLIENT;
    }

    public String getName() {
        return "cpp-bitserializer";
    }

    public String getHelp() {
        return "C++ client/models generator with advanced validation based on BitSerializer";
    }

    public CppBitSerializerClientCodegen() {
        super();

        modifyFeatureSet(features -> features
                .includeDocumentationFeatures(DocumentationFeature.Readme)
                .securityFeatures(EnumSet.noneOf(SecurityFeature.class))
                .includeDataTypeFeatures(
                        DataTypeFeature.Int32,
                        DataTypeFeature.Int64,
                        DataTypeFeature.Float,
                        DataTypeFeature.Double,
                        DataTypeFeature.String,
                        DataTypeFeature.Boolean,
                        DataTypeFeature.Enum,
                        DataTypeFeature.Array,
                        DataTypeFeature.Maps,
                        DataTypeFeature.Object,
                        DataTypeFeature.Null
                )
                .excludeDataTypeFeatures(
                        DataTypeFeature.Decimal,
                        DataTypeFeature.Date,
                        DataTypeFeature.DateTime,
                        DataTypeFeature.Uuid,
                        DataTypeFeature.Byte,
                        DataTypeFeature.Binary,
                        DataTypeFeature.Password
                )
        );

        outputFolder = "generated-code" + File.separator + "cpp-bitserializer";
        apiTemplateFiles.put("api-header.mustache", ".h");
        apiTemplateFiles.put("api-source.mustache", ".cpp");
        apiPackage = "apis";

        addOption(CodegenConstants.PACKAGE_NAME, "C++ package and library name.", DEFAULT_PACKAGE_NAME);
        addOption(CodegenConstants.API_PACKAGE, "C++ namespace for apis.", apiPackage);
    }

    @Override
    public void processOpts() {
        super.processOpts();

        if (additionalProperties.containsKey(CodegenConstants.PACKAGE_NAME)) {
            packageName = additionalProperties.get(CodegenConstants.PACKAGE_NAME).toString();
        }
        additionalProperties.put(CodegenConstants.PACKAGE_NAME, packageName);
        additionalProperties.put("apiNamespace", apiPackage.replaceAll("\\.", "::"));

        supportingFiles.add(new SupportingFile("README.mustache", "", "README.md"));
        supportingFiles.add(new SupportingFile("CMakeLists.txt.mustache", "", "CMakeLists.txt"));

        boolean generateModels = !Boolean.FALSE.equals(additionalProperties.get(CodegenConstants.GENERATE_MODELS));
        boolean generateApis = !Boolean.FALSE.equals(additionalProperties.get(CodegenConstants.GENERATE_APIS));

        boolean hasModels = generateModels && openAPI != null && openAPI.getComponents() != null
                && openAPI.getComponents().getSchemas() != null
                && !openAPI.getComponents().getSchemas().isEmpty();

        boolean hasApis = generateApis && openAPI != null && openAPI.getPaths() != null
                && !openAPI.getPaths().isEmpty();

        additionalProperties.put("hasModels", hasModels);
        additionalProperties.put("hasApis", hasApis);
    }
}
