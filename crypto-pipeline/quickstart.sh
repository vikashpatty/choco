#!/bin/bash

# Crypto-Pipeline Quick Start Script
# This script sets up and runs the entire crypto-pipeline

set -e

echo "🚀 Crypto-Pipeline Quick Start"
echo "=============================="

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Step 1: Check Prerequisites
echo -e "${BLUE}[1/5] Checking prerequisites...${NC}"

if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Please install JDK 17+"
    exit 1
fi
JAVA_VERSION=$(java -version 2>&1 | head -1)
echo -e "${GREEN}✓ Java found: $JAVA_VERSION${NC}"

if ! command -v mvn &> /dev/null; then
    echo "❌ Maven not found. Please install Maven 3.8.1+"
    exit 1
fi
echo -e "${GREEN}✓ Maven found$(NC}"

# Step 2: Check if Docker is available
echo -e "${BLUE}[2/5] Checking Docker...${NC}"

if command -v docker &> /dev/null && command -v docker-compose &> /dev/null; then
    echo -e "${GREEN}✓ Docker and Docker Compose found${NC}"
    
    # Ask user if they want to use Docker
    read -p "Do you want to start Kafka and MongoDB using Docker Compose? (y/n) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        echo -e "${YELLOW}Starting Kafka and MongoDB...${NC}"
        docker-compose up -d
        echo -e "${GREEN}✓ Services started. Waiting 30 seconds for initialization...${NC}"
        sleep 30
        USE_DOCKER=true
    else
        USE_DOCKER=false
    fi
else
    echo -e "${YELLOW}⚠ Docker not found. Please ensure Kafka and MongoDB are running locally.${NC}"
    USE_DOCKER=false
    
    # Check if local services are running
    if ! nc -z localhost 9092 2>/dev/null; then
        echo "❌ Kafka not found on localhost:9092"
        echo "Please start Kafka and try again."
        exit 1
    fi
    
    if ! nc -z localhost 27017 2>/dev/null; then
        echo "❌ MongoDB not found on localhost:27017"
        echo "Please start MongoDB and try again."
        exit 1
    fi
    
    echo -e "${GREEN}✓ Local Kafka and MongoDB are running${NC}"
fi

# Step 3: Check OpenAI API Key
echo -e "${BLUE}[3/5] Checking OpenAI API Key...${NC}"

if [ -z "$OPENAI_API_KEY" ]; then
    read -p "Enter your OpenAI API Key (or press Enter to skip LLM): " OPENAI_API_KEY
    if [ -z "$OPENAI_API_KEY" ]; then
        echo -e "${YELLOW}⚠ LLM sentiment analysis will be disabled${NC}"
        LLM_ENABLED=false
    else
        export OPENAI_API_KEY
        echo -e "${GREEN}✓ OpenAI API Key set${NC}"
        LLM_ENABLED=true
    fi
else
    echo -e "${GREEN}✓ OpenAI API Key found in environment${NC}"
    LLM_ENABLED=true
fi

# Step 4: Build the Project
echo -e "${BLUE}[4/5] Building project...${NC}"

cd crypto-pipeline
mvn clean package -DskipTests -q
echo -e "${GREEN}✓ Build successful${NC}"

# Step 5: Start the Application
echo -e "${BLUE}[5/5] Starting application...${NC}"
echo ""
echo -e "${YELLOW}Application will run at: http://localhost:8080${NC}"
echo -e "${YELLOW}Press Ctrl+C to stop${NC}"
echo ""

if [ "$LLM_ENABLED" = true ]; then
    mvn spring-boot:run -Dspring-boot.run.arguments="--app.llm.enabled=true"
else
    mvn spring-boot:run -Dspring-boot.run.arguments="--app.llm.enabled=false"
fi
