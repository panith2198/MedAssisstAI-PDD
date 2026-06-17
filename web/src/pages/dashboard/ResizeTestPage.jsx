import React from 'react';
import { ResizablePanelGroup, ResizablePanel, ResizableHandle } from '../../components/ui/resizable';

export default function ResizeTestPage() {
  return (
    <div style={{ width: '100%', height: '100vh', padding: '20px' }}>
      <h1 style={{ marginBottom: '20px', color: 'white' }}>Resize Test</h1>
      <div style={{ width: '100%', height: '80vh', border: '1px solid white' }}>
        <ResizablePanelGroup orientation="horizontal">
          <ResizablePanel id="left" defaultSize={50} minSize={20}>
            <div style={{ padding: '20px', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'white', fontSize: '24px' }}>
              One
            </div>
          </ResizablePanel>
          <ResizableHandle withHandle />
          <ResizablePanel id="right" defaultSize={50} minSize={20}>
            <ResizablePanelGroup orientation="vertical">
              <ResizablePanel id="top" defaultSize={50} minSize={20}>
                <div style={{ padding: '20px', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'white', fontSize: '24px' }}>
                  Two
                </div>
              </ResizablePanel>
              <ResizableHandle withHandle />
              <ResizablePanel id="bottom" defaultSize={50} minSize={20}>
                <div style={{ padding: '20px', height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'white', fontSize: '24px' }}>
                  Three
                </div>
              </ResizablePanel>
            </ResizablePanelGroup>
          </ResizablePanel>
        </ResizablePanelGroup>
      </div>
    </div>
  );
}
