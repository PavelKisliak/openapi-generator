package org.openapitools.codegen.options;

import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.languages.CppBitSerializerClientCodegen;

import com.google.common.collect.ImmutableMap;

import java.util.Map;

public class CppBitSerializerClientCodegenOptionsProvider implements OptionsProvider {
    public static final String PACKAGE_NAME_VALUE = "CppBitSerializerOpenAPIClient";

    @Override
    public String getLanguage() {
        return "cpp-bitserializer";
    }

    @Override
    public Map<String, String> createOptions() {
        ImmutableMap.Builder<String, String> builder = new ImmutableMap.Builder<String, String>();
        return builder
                .put(CodegenConstants.MODEL_PACKAGE, "models")
                .put(CodegenConstants.API_PACKAGE, "apis")
                .put("reservedWordPrefix", "r_")
                .put("variableNameFirstCharacterUppercase", "false")
                .put(CppBitSerializerClientCodegen.OPTIONAL_STRATEGY,
                        CppBitSerializerClientCodegen.OPTIONAL_STRATEGY_NO_DEFAULT)
                .put(CodegenConstants.PACKAGE_NAME, PACKAGE_NAME_VALUE)
                .build();
    }

    @Override
    public boolean isServer() {
        return false;
    }
}
