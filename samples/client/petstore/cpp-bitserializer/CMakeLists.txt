cmake_minimum_required(VERSION 3.16)

project(CppBitSerializerPetstoreClientTests CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

include(FetchContent)

# BitSerializer nullable support is not released yet, so the sample is pinned
# to a commit from `pavel/dev`. Replace the tag with `v0.92` after the release.
set(BITSERIALIZER_GIT_REPOSITORY "https://github.com/PavelKisliak/BitSerializer.git" CACHE STRING "")
set(BITSERIALIZER_GIT_TAG "199404aed8b29f0b14fcd4cd7132581f966fb67e" CACHE STRING "")

set(BUILD_JSON_ARCHIVE ON CACHE BOOL "" FORCE)
set(BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(BUILD_BENCHMARKS OFF CACHE BOOL "" FORCE)
set(BUILD_SAMPLES OFF CACHE BOOL "" FORCE)

FetchContent_Declare(bitserializer
    GIT_REPOSITORY ${BITSERIALIZER_GIT_REPOSITORY}
    GIT_TAG ${BITSERIALIZER_GIT_TAG}
    GIT_SHALLOW FALSE)
FetchContent_MakeAvailable(bitserializer)

enable_testing()

add_subdirectory(generated)
add_subdirectory(tests)
