package io.github.hazymorning.zuhause.connect

/** Where Connect is: looking for servers, an address being typed, Home Assistant's page, or the first load. */
enum class ConnectStep { Discovery, Address, SignIn, FirstLoad }
