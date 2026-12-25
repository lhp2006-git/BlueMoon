import { Component, type ErrorInfo, type ReactNode } from 'react';
import { ErrorState } from '@/components/common/ErrorState';

interface ErrorBoundaryProps {
  children: ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  public state: ErrorBoundaryState = {
    hasError: false,
    message: '',
  };

  public static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return {
      hasError: true,
      message: error.message || 'Đã xảy ra lỗi hiển thị không mong muốn.',
    };
  }

  public componentDidCatch(_error: Error, _info: ErrorInfo): void {
    // Handled gracefully by fallback UI without leaking sensitive details to console
  }

  public render(): ReactNode {
    if (this.state.hasError) {
      return (
        <div className="flex min-h-screen items-center justify-center bg-background p-6">
          <div className="w-full max-w-lg">
            <ErrorState
              title="Ứng dụng gặp sự cố hiển thị"
              message={this.state.message}
              onRetry={() => window.location.reload()}
            />
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
