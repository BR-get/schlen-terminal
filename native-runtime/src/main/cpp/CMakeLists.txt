cmake_minimum_required(VERSION 3.22.1)
project(schlen-native-runtime)

add_library(schlen_pty SHARED pty_jni.cpp)

find_library(log-lib log)

target_link_libraries(schlen_pty ${log-lib})
