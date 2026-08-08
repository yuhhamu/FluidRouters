# Third-Party Code Notice

FluidRouters is an addon for [ModularRouters](https://github.com/desht/ModularRouters) by Des Herriott,
and depends on it at build/runtime. In addition, several files under
`com.yuuhamu.fluidrouters.item.module` and `com.yuuhamu.fluidrouters.logic.compiled` are directly
adapted from ModularRouters' source code (structure, algorithms, and in some cases NBT key names are
copied, with item/inventory handling changed to fluid/tank handling). This is permitted under
ModularRouters' MIT license, reproduced below, and this notice is included per its terms
("The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software").

Affected files (adapted from the corresponding classes in `me.desht.modularrouters`):
- `item/module/FluidDistributorModule.java` (from `item.module.DistributorModule`)
- `logic/compiled/CompiledFluidDistributorModule.java` (from `logic.compiled.CompiledDistributorModule`)

## ModularRouters License (MIT)

The MIT License (MIT)

Copyright (c) 2016 Des Herriott

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
associated documentation files (the "Software"), to deal in the Software without restriction,
including without limitation the rights to use, copy, modify, merge, publish, distribute,
sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT
OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
