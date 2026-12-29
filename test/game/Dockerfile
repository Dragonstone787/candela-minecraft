# A screen, a window manager and software graphics to play Minecraft without a display. Java comes from $CANDELA_BENCH/jdk.
FROM ubuntu:26.04
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends \
      xvfb xauth x11-xserver-utils x11-utils xdotool imagemagick python3 openbox \
      libgl1 libglx-mesa0 libgl1-mesa-dri libegl1 mesa-vulkan-drivers libvulkan1 \
      libxrandr2 libxcursor1 libxi6 libxinerama1 libxxf86vm1 libxtst6 libxss1 libxkbcommon0 libopenal1 libfreetype6 fontconfig fonts-dejavu-core \
      >/dev/null && rm -rf /var/lib/apt/lists/*
