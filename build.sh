#!/bin/bash
echo "🔨 Building Azan Proxy Maker Backend..."

# Create libs directory if it doesn't exist
mkdir -p libs

# Download JSON library if not exists
if [ ! -f libs/json-20231013.jar ]; then
    echo "📥 Downloading JSON library..."
    wget -O libs/json-20231013.jar https://repo1.maven.org/maven2/org/json/json/20231013/json-20231013.jar
fi

# Compile Java files
echo "🔧 Compiling Java source files..."
javac -cp "libs/*" *.java

if [ $? -eq 0 ]; then
    echo "✅ Build successful!"
    echo "🚀 Run with: java -cp .:libs/* Server"
else
    echo "❌ Build failed!"
    exit 1
fi