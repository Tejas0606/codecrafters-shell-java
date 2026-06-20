#!/bin/bash
# Test scenario for reaping multiple background jobs
echo "Starting test..."

# Start background jobs
sleep 500 &
sleep 5 &
sleep 6 &

# Wait for 7 seconds to let 2nd and 3rd jobs finish
sleep 7

# Run jobs command
# We expect to see Job 1 (Running), Job 2 (Done)- and Job 3 (Done)+
# Actually, the order might depend on how fast they start.
# But Job 3 should be +, Job 2 should be -.
echo "First jobs call:"
jobs

# Run jobs again
# We expect to see only Job 1 (Running)+
echo "Second jobs call:"
jobs
