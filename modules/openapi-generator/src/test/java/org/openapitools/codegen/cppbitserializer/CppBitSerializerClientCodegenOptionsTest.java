package org.openapitools.codegen.cpp.bitserializer;

import org.openapitools.codegen.AbstractOptionsTest;
import org.openapitools.codegen.CodegenConfig;
import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.languages.CppBitSerializerClientCodegen;
import org.openapitools.codegen.options.CppBitSerializerClientCodegenOptionsProvider;
import org.testng.Assert;

import static org.mockito.Mockito.mock;

public class CppBitSerializerClientCodegenOptionsTest extends AbstractOptionsTest {
    private final CppBitSerializerClientCodegen codegen =
            mock(CppBitSerializerClientCodegen.class, mockSettings);

    public CppBitSerializerClientCodegenOptionsTest() {
        super(new CppBitSerializerClientCodegenOptionsProvider());
    }

    @Override
    protected CodegenConfig getCodegenConfig() {
        return codegen;
    }

    @Override
    protected void verifyOptions() {
        Assert.assertEquals(codegen.additionalProperties().get(CppBitSerializerClientCodegen.OPTIONAL_STRATEGY),
                CppBitSerializerClientCodegen.OPTIONAL_STRATEGY_NO_DEFAULT);
        Assert.assertEquals(codegen.additionalProperties().get(CodegenConstants.PACKAGE_NAME),
                CppBitSerializerClientCodegenOptionsProvider.PACKAGE_NAME_VALUE);
        Assert.assertEquals(codegen.additionalProperties().get("modelNamespace"), "models");
        Assert.assertEquals(codegen.additionalProperties().get("apiNamespace"), "apis");
    }
}
