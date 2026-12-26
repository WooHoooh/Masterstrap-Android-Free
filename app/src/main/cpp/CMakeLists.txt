cmake_minimum_required(VERSION 3.22.1)
project(masterstrap_abi C)

add_library(masterstrap_abi SHARED abi_guard.c)

find_library(log-lib log)
target_link_libraries(masterstrap_abi ${log-lib})
